package br.ufg.sate.api;

import br.ufg.sate.api.model.ClienteDocument;
import br.ufg.sate.api.model.OrdemServicoDocument;
import br.ufg.sate.api.model.ServicoDocument;
import br.ufg.sate.api.model.StatusOrdemServico;
import br.ufg.sate.api.repository.*;
import com.mongodb.client.model.Filters;
import org.bson.Document;
import org.bson.types.Decimal128;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.ContextConfiguration;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

import static org.assertj.core.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("mongo-it")
@ContextConfiguration(initializers = IsolamentoMongoIT.class)
class PersistenciaDocumentalIT {

    @Autowired private MongoTemplate mongo;
    @Autowired private ClienteRepository clientes;
    @Autowired private EquipamentoRepository equipamentos;
    @Autowired private TecnicoRepository tecnicos;
    @Autowired private ServicoRepository servicos;
    @Autowired private OrdemServicoRepository ordens;
    @Autowired private OrdemServicoConsultas consultas;

    @Test
    void persisteReferenciasBsonComposicaoEValoresHistoricos() {
        var cliente = clientes.insert(MongoFixtures.cliente());
        var equipamento = equipamentos.insert(MongoFixtures.equipamento(cliente.id()));
        var outroEquipamento = equipamentos.insert(MongoFixtures.equipamento(cliente.id()));
        var tecnico = tecnicos.insert(MongoFixtures.tecnico());
        var servico = servicos.insert(MongoFixtures.servico());
        var ordem = ordens.insert(MongoFixtures.ordemCompleta(equipamento.id(), tecnico.id(), servico.id()));
        var outraOrdem = ordens.insert(MongoFixtures.ordemCompleta(equipamento.id(), tecnico.id(), servico.id()));

        assertThat(clientes.findById(cliente.id())).contains(cliente);
        assertThat(equipamentos.findByClienteId(cliente.id(), Sort.by("id")))
                .containsExactlyInAnyOrder(equipamento, outroEquipamento);
        assertThat(ordens.findById(ordem.id())).contains(ordem);
        assertThat(consultas.listar(List.of(equipamento.id()), tecnico.id(), StatusOrdemServico.CONCLUIDA))
                .containsExactlyInAnyOrder(ordem, outraOrdem);

        var raw = bson("ordens_servico", ordem.id());
        assertThat(raw).doesNotContainKey("_class");
        assertThat(raw.get("_id")).isInstanceOf(String.class).isEqualTo(ordem.id());
        assertThat(raw.get("equipamentoId")).isEqualTo(equipamento.id());
        assertThat(raw.get("tecnicoId")).isEqualTo(tecnico.id());
        assertThat(raw.get("status")).isEqualTo("CONCLUIDA");
        assertThat(raw.get("dataAbertura")).isInstanceOf(Date.class).isEqualTo(Date.from(ordem.dataAbertura()));
        assertThat(raw.get("dataConclusao")).isEqualTo(Date.from(ordem.dataConclusao()));
        assertThat(raw.get("valorTotal")).isEqualTo(Decimal128.parse("172.50"));
        var diagnostico = raw.get("diagnostico", Document.class);
        assertThat(diagnostico.getString("id")).isEqualTo(ordem.diagnostico().id());
        assertThat(diagnostico.get("dataDiagnostico")).isInstanceOf(Date.class);
        assertThat(raw.getList("itens", Document.class)).hasSize(2).first().satisfies(item -> {
            assertThat(item.getString("id")).isEqualTo(ordem.itens().getFirst().id());
            assertThat(item.getString("servicoId")).isEqualTo(servico.id());
            assertThat(item.get("valorUnitario")).isEqualTo(Decimal128.parse("80.00"));
        });
        assertThat(bson("servicos", servico.id()).get("valorBase")).isEqualTo(Decimal128.parse("100.00"));

        servicos.save(new ServicoDocument(servico.id(), servico.nome(), servico.descricao(), new BigDecimal("150")));
        assertThat(ordens.findById(ordem.id()).orElseThrow().itens().getFirst().valorUnitario())
                .isEqualTo(new BigDecimal("80.00"));
        assertThat(mongo.getCollection("ordens_servico").find(Filters.eq("itens.servicoId", servico.id()))
                .hintString("ordem_item_servico").into(new ArrayList<>()))
                .extracting(documento -> documento.getString("_id")).containsExactlyInAnyOrder(ordem.id(), outraOrdem.id());
    }

    @Test
    void verificaIndicesReaisERejeitaCpfDuplicado() {
        var cliente = clientes.insert(MongoFixtures.cliente());
        var duplicado = new ClienteDocument(MongoFixtures.uuid(), cliente.nome(), cliente.cpf(),
                cliente.telefone(), cliente.email());
        assertThatThrownBy(() -> clientes.insert(duplicado)).isInstanceOf(DuplicateKeyException.class);
        assertThat(clientes.findByCpf(cliente.cpf())).contains(cliente);
        assertThat(clientes.findById(duplicado.id())).isEmpty();

        assertThat(indice("clientes", "cpf_unico").getBoolean("unique")).isTrue();
        assertThat(indice("clientes", "cpf_unico").get("key")).isEqualTo(new Document("cpf", 1));
        assertThat(indice("equipamentos", "equipamento_cliente").get("key")).isEqualTo(new Document("clienteId", 1));
        assertThat(indice("equipamentos", "equipamento_serie").getBoolean("unique", false)).isFalse();
        for (String campo : List.of("equipamento", "tecnico", "status")) {
            String chave = campo.equals("status") ? "status" : campo + "Id";
            assertThat(indice("ordens_servico", "ordem_" + campo + "_abertura").get("key"))
                    .isEqualTo(new Document(chave, 1).append("dataAbertura", -1));
        }
        assertThat(indice("ordens_servico", "ordem_item_servico").get("key"))
                .isEqualTo(new Document("itens.servicoId", 1));
    }

    @Test
    void atualizaEExcluiFixtureSemVinculosPeloRepositorio() {
        var original = servicos.insert(MongoFixtures.servico());
        var alterado = new ServicoDocument(original.id(), "Novo título", original.descricao(), original.valorBase());
        servicos.save(alterado);
        assertThat(servicos.findById(original.id())).contains(alterado);
        servicos.deleteById(original.id());
        assertThat(servicos.findById(original.id())).isEmpty();
    }

    @Test
    void gravaComposicaoConjuntaEPreservaDocumentoAoRejeitarTotalInvalido() {
        var cliente = clientes.insert(MongoFixtures.cliente());
        var equipamento = equipamentos.insert(MongoFixtures.equipamento(cliente.id()));
        var tecnico = tecnicos.insert(MongoFixtures.tecnico());
        var servico = servicos.insert(MongoFixtures.servico());
        var ordem = ordens.insert(new OrdemServicoDocument(MongoFixtures.uuid(), equipamento.id(), null,
                MongoFixtures.ABERTURA, null, "Aquecimento", StatusOrdemServico.ABERTA,
                BigDecimal.ZERO, null, List.of()));
        var completa = MongoFixtures.ordemCompleta(equipamento.id(), tecnico.id(), servico.id());
        var composta = recompor(ordem, completa, completa.valorTotal());
        assertThat(ordens.save(composta)).isEqualTo(composta);
        var antes = bson("ordens_servico", ordem.id());

        assertThatIllegalArgumentException().isThrownBy(() -> ordens.save(recompor(ordem, completa, BigDecimal.ONE)));
        assertThat(bson("ordens_servico", ordem.id())).isEqualTo(antes);
        assertThat(ordens.findById(ordem.id())).contains(composta);
    }

    @Test
    void distingueDataAusenteDeEpochEPreservaUuidSemSobrescrita() {
        var cliente = clientes.insert(MongoFixtures.cliente());
        var equipamento = equipamentos.insert(MongoFixtures.equipamento(cliente.id()));
        var epoch = java.time.Instant.EPOCH;
        var anterior = ordens.insert(new OrdemServicoDocument(MongoFixtures.uuid(), equipamento.id(), null,
                epoch.minusMillis(1), epoch, "Conclusão no epoch", StatusOrdemServico.CONCLUIDA,
                BigDecimal.ZERO, null, List.of()));
        var aberta = ordens.insert(new OrdemServicoDocument(MongoFixtures.uuid(), equipamento.id(), null,
                epoch, null, "Sem conclusão", StatusOrdemServico.ABERTA, BigDecimal.ZERO, null, List.of()));
        assertThat(bson("ordens_servico", anterior.id()).getDate("dataAbertura")).isEqualTo(new Date(-1));
        assertThat(bson("ordens_servico", anterior.id()).getDate("dataConclusao")).isEqualTo(new Date(0));
        assertThat(bson("ordens_servico", aberta.id())).doesNotContainKey("dataConclusao");
        assertThat(ordens.findById(anterior.id())).contains(anterior);
        assertThat(ordens.findById(aberta.id())).contains(aberta);
        var duplicada = new OrdemServicoDocument(aberta.id(), equipamento.id(), null, epoch, null,
                "Não sobrescrever", StatusOrdemServico.ABERTA, BigDecimal.ZERO, null, List.of());
        assertThatThrownBy(() -> ordens.insert(duplicada)).isInstanceOf(DuplicateKeyException.class);
        assertThat(ordens.findById(aberta.id())).contains(aberta);
    }

    @Test
    void ordenaHistoricoPorAberturaEUuidECombinaFiltrosSemVazarOrdens() {
        var cliente = clientes.insert(MongoFixtures.cliente());
        var equipamento = equipamentos.insert(MongoFixtures.equipamento(cliente.id()));
        var tecnico = tecnicos.insert(MongoFixtures.tecnico());
        var servico = servicos.insert(MongoFixtures.servico());
        var primeira = ordens.insert(MongoFixtures.ordemCompleta(equipamento.id(), tecnico.id(), servico.id()));
        var segunda = ordens.insert(MongoFixtures.ordemCompleta(equipamento.id(), tecnico.id(), servico.id()));
        var recente = ordens.insert(new OrdemServicoDocument(MongoFixtures.uuid(), equipamento.id(), null,
                primeira.dataAbertura().plusMillis(1), null, "Mais recente", StatusOrdemServico.ABERTA,
                BigDecimal.ZERO, null, List.of()));
        var empatadas = java.util.stream.Stream.of(primeira.id(), segunda.id()).sorted().toList();
        assertThat(consultas.listar(List.of(equipamento.id()), null, null)).extracting(OrdemServicoDocument::id)
                .containsExactly(recente.id(), empatadas.getFirst(), empatadas.getLast());
        assertThat(consultas.listar(List.of(equipamento.id()), tecnico.id(), StatusOrdemServico.ABERTA)).isEmpty();
        assertThat(consultas.listar(List.of(), tecnico.id(), null)).isEmpty();
    }

    private static OrdemServicoDocument recompor(OrdemServicoDocument ordem, OrdemServicoDocument completa,
                                                 BigDecimal valor) {
        return new OrdemServicoDocument(ordem.id(), ordem.equipamentoId(), completa.tecnicoId(),
                ordem.dataAbertura(), completa.dataConclusao(), ordem.descricaoProblema(), completa.status(),
                valor, completa.diagnostico(), completa.itens());
    }

    private Document bson(String colecao, String id) {
        return mongo.getCollection(colecao).find(Filters.eq("_id", id)).first();
    }

    private Document indice(String colecao, String id) {
        return mongo.getCollection(colecao).listIndexes().into(new ArrayList<>()).stream()
                .filter(indice -> id.equals(indice.getString("name"))).findFirst().orElseThrow();
    }
}
