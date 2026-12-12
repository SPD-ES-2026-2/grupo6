package br.ufg.sate.integrador;

import io.lettuce.core.ScriptOutputType;
import io.lettuce.core.api.sync.RedisCommands;

import java.util.UUID;

/** Guarda comandos encaminhados até o destino confirmar a aplicação. */
final class EntregasPendentes {

    private static final String TENTAR = """
            local partida = redis.call('HGET', KEYS[1], ARGV[1])
            if not partida then return 0 end
            local tentativas = redis.call('HINCRBY', KEYS[2], ARGV[1], 1)
            if tentativas > 10 then
                redis.call('HSET', KEYS[3], ARGV[1], partida)
                redis.call('HDEL', KEYS[1], ARGV[1])
                redis.call('HDEL', KEYS[2], ARGV[1])
                return -1
            end
            redis.call('PUBLISH', ARGV[2], partida)
            return tentativas
            """;

    private static final String CONFIRMAR = """
            if redis.call('HEXISTS', KEYS[1], ARGV[1]) == 0 then return 0 end
            redis.call('HSET', KEYS[3], ARGV[1], ARGV[2])
            redis.call('HDEL', KEYS[1], ARGV[1])
            redis.call('HDEL', KEYS[2], ARGV[1])
            return 1
            """;

    private final RedisCommands<String, String> redis;
    private final Canais canais;

    EntregasPendentes(RedisCommands<String, String> redis, Canais canais) {
        this.redis = redis;
        this.canais = canais;
    }

    void encaminhar(Evento.Origem destino, UUID id, String comando) {
        String[] chaves = chaves(destino);
        String[] controle = {chaves[0], chaves[2], chaves[3]};
        long novo = redis.eval("""
                if redis.call('HEXISTS', KEYS[2], ARGV[1]) == 1
                    or redis.call('HEXISTS', KEYS[3], ARGV[1]) == 1 then return 0 end
                return redis.call('HSETNX', KEYS[1], ARGV[1], ARGV[2])
                """, ScriptOutputType.INTEGER, controle, id.toString(), comando);
        if (novo == 0) {
            String aplicado = redis.hget(chaves[3], id.toString());
            String falha = redis.hget(chaves[2], id.toString());
            if (aplicado != null || falha != null) {
                // Reenvia o resultado terminal se a origem perdeu a primeira notificação.
                String resultado = aplicado != null ? "APLICADO" : "REJEITADO".equals(falha) ? "REJEITADO" : "ESGOTADO";
                redis.publish(canais.confirmacoes(), "{\"eventId\":\"" + id + "\",\"destino\":\""
                        + destino + "\",\"resultado\":\"" + resultado + "\"}");
            }
        }
        if (novo == 1) {
            tentar(destino, id.toString());
        }
    }

    void recuperar() {
        for (Evento.Origem destino : Evento.Origem.values()) {
            String chave = chaves(destino)[0];
            var cursor = redis.hscan(chave);
            while (true) {
                for (String id : cursor.getMap().keySet()) {
                    tentar(destino, id);
                }
                if (cursor.isFinished()) {
                    break;
                }
                cursor = redis.hscan(chave, cursor);
            }
        }
    }

    void confirmar(Confirmacao ack) {
        if (ack == null || ack.eventId() == null || ack.destino() == null || ack.resultado() == null) {
            throw new IllegalArgumentException("Confirmação inválida.");
        }
        String[] chaves = chaves(ack.destino());
        String terminal = ack.resultado() == Resultado.APLICADO ? chaves[3] : chaves[2];
        redis.eval(CONFIRMAR, ScriptOutputType.INTEGER, new String[]{chaves[0], chaves[1], terminal},
                ack.eventId().toString(), ack.resultado().name());
    }

    private void tentar(Evento.Origem destino, String id) {
        String[] chaves = chaves(destino);
        long tentativas = redis.eval(TENTAR, ScriptOutputType.INTEGER,
                new String[]{chaves[0], chaves[1], chaves[2]}, id, canais.comandos(destino));
        if (tentativas == -1) {
            redis.publish(canais.erros(), "{\"eventId\":\"" + id + "\",\"destino\":\""
                    + destino + "\",\"categoria\":\"TENTATIVAS_ESGOTADAS\"}");
        }
    }

    private String[] chaves(Evento.Origem destino) {
        String base = canais.comandos(destino);
        return new String[]{base + ":pendentes", base + ":tentativas", base + ":falhas", base + ":confirmados"};
    }

    record Confirmacao(UUID eventId, Evento.Origem destino, Resultado resultado) {}
    enum Resultado { APLICADO, REJEITADO }
}
