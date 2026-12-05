package br.ufg.sate.api;

import br.ufg.sate.api.dto.*;
import br.ufg.sate.api.model.StatusOrdemServico;
import br.ufg.sate.api.repository.ClienteRepository;
import br.ufg.sate.api.repository.EquipamentoRepository;
import br.ufg.sate.api.repository.OrdemServicoRepository;
import br.ufg.sate.api.repository.ServicoRepository;
import br.ufg.sate.api.repository.TecnicoRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.ContextConfiguration;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.boot.test.context.SpringBootTest.WebEnvironment.RANDOM_PORT;

@SpringBootTest(webEnvironment = RANDOM_PORT)
@ActiveProfiles("mongo-it")
@ContextConfiguration(initializers = IsolamentoMongoIT.class)
class FluxoHttpIT {

    private static final String CLIENTES = "/api/v1/clientes";
    private static final String EQUIPAMENTOS = "/api/v1/equipamentos";
    private static final String ORDENS = "/api/v1/ordens-servico";

    @Autowired private TestRestTemplate http;
    @Autowired private ClienteRepository clientes;
    @Autowired private EquipamentoRepository equipamentos;
    @Autowired private OrdemServicoRepository ordens;
    @Autowired private TecnicoRepository tecnicos;
    @Autowired private ServicoRepository servicos;

    @Test
    void cadastraClienteEquipamentoESolicitacaoPorHttpComMongoReal() {
        var dados = new CadastroCliente(MongoFixtures.NOME, MongoFixtures.cpf(), "0000-0000", "teste@example.test");
        var clienteCriado = http.postForEntity(CLIENTES, dados, ClienteDto.class);
        assertThat(clienteCriado.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        var cliente = clienteCriado.getBody();
        assertThat(http.getForObject(clienteCriado.getHeaders().getLocation().getPath(), ClienteDto.class))
                .isEqualTo(cliente);
        assertThat(http.postForEntity(CLIENTES, dados, ProblemDetail.class).getStatusCode())
                .isEqualTo(HttpStatus.CONFLICT);

        var incluir = new CadastroEquipamento("Notebook", "Marca Teste", "Modelo A", "DEMO-001", cliente.id());
        var equipamentoCriado = http.postForEntity(EQUIPAMENTOS, incluir, EquipamentoDto.class);
        assertThat(equipamentoCriado.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        var equipamento = equipamentoCriado.getBody();
        assertThat(http.getForObject(EQUIPAMENTOS + "?clienteId={id}&numeroSerie=DEMO-001",
                EquipamentoDto[].class, cliente.id())).containsExactly(equipamento);

        var ordemCriada = http.postForEntity(ORDENS, new SolicitacaoAssistencia(equipamento.id(), "Não liga"), OrdemDto.class);
        assertThat(ordemCriada.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        var ordem = ordemCriada.getBody();
        String ordemUri = ordemCriada.getHeaders().getLocation().getPath();
        assertThat(http.getForObject(ordemUri, OrdemDto.class)).isEqualTo(ordem);
        assertThat(http.getForObject(ordemUri + "/status", SituacaoOrdemDto.class).status())
                .isEqualTo(StatusOrdemServico.ABERTA);
        assertThat(ordem.valorTotal()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(ordem.itens()).isEmpty();
        assertThat(http.getForObject(EQUIPAMENTOS + "/{id}/historico", OrdemDto[].class, equipamento.id()))
                .containsExactly(ordem);
        assertThat(http.getForObject(ORDENS + "?clienteId={id}&status=ABERTA", OrdemDto[].class, cliente.id()))
                .containsExactly(ordem);

        assertThat(http.exchange(CLIENTES + "/{id}", HttpMethod.DELETE, null, ProblemDetail.class, cliente.id())
                .getStatusCode()).isEqualTo(HttpStatus.METHOD_NOT_ALLOWED);
        assertThat(http.exchange(EQUIPAMENTOS + "/{id}", HttpMethod.DELETE, null, ProblemDetail.class, equipamento.id())
                .getStatusCode()).isEqualTo(HttpStatus.METHOD_NOT_ALLOWED);
        assertThat(clientes.findById(cliente.id())).isPresent();
        assertThat(equipamentos.findById(equipamento.id())).isPresent();
        assertThat(ordens.findById(ordem.id())).hasValueSatisfying(d -> {
            assertThat(d.equipamentoId()).isEqualTo(equipamento.id());
            assertThat(d.dataAbertura()).isEqualTo(ordem.dataAbertura());
        });
    }

    @Test
    void consultaComposicaoTecnicoECatalogoPersistidosPorFixture() {
        var cliente = clientes.insert(MongoFixtures.cliente());
        var equipamento = equipamentos.insert(MongoFixtures.equipamento(cliente.id()));
        var tecnico = tecnicos.insert(MongoFixtures.tecnico());
        var servico = servicos.insert(MongoFixtures.servico());
        var ordem = ordens.insert(MongoFixtures.ordemCompleta(equipamento.id(), tecnico.id(), servico.id()));
        String uri = ORDENS + "/" + ordem.id();

        var diagnostico = http.getForObject(uri + "/diagnostico", DiagnosticoDto.class);
        assertThat(diagnostico.descricao()).isEqualTo(ordem.diagnostico().descricao());
        assertThat(diagnostico.dataDiagnostico()).isEqualTo(ordem.diagnostico().dataDiagnostico());
        var itens = http.getForObject(uri + "/itens", ItemDto[].class);
        assertThat(itens).hasSize(2);
        assertThat(itens[0]).satisfies(item -> {
            assertThat(item.servicoId()).isEqualTo(servico.id());
            assertThat(item.valorUnitario()).isEqualByComparingTo("80.00");
        });
        var orcamento = http.getForObject(uri + "/orcamento", OrcamentoDto.class);
        assertThat(orcamento.valorTotal()).isEqualByComparingTo("172.50");
        assertThat(orcamento.itens()).containsExactly(itens);
        assertThat(http.getForObject("/api/v1/tecnicos/{id}", TecnicoDto.class, tecnico.id()).id())
                .isEqualTo(tecnico.id());
        assertThat(http.getForObject("/api/v1/servicos/{id}", ServicoDto.class, servico.id()).valorBase())
                .isEqualByComparingTo("100.00");
        assertThat(http.getForObject(ORDENS + "?equipamentoId={e}&tecnicoId={t}&status=CONCLUIDA",
                OrdemDto[].class, equipamento.id(), tecnico.id())).extracting(OrdemDto::id).containsExactly(ordem.id());
    }

    @Test
    void rejeitaReferenciasInexistentesPorHttp() {
        var dados = new CadastroEquipamento("Notebook", "Marca", "Modelo", "S1", MongoFixtures.uuid());
        assertThat(http.postForEntity(EQUIPAMENTOS, dados, ProblemDetail.class).getStatusCode())
                .isEqualTo(HttpStatus.NOT_FOUND);
        var solicitacao = new SolicitacaoAssistencia(MongoFixtures.uuid(), "Teste");
        assertThat(http.postForEntity(ORDENS, solicitacao, ProblemDetail.class).getStatusCode())
                .isEqualTo(HttpStatus.NOT_FOUND);
    }
}
