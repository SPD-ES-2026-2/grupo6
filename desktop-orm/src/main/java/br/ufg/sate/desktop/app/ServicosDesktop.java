package br.ufg.sate.desktop.app;

import br.ufg.sate.desktop.service.ClienteService;
import br.ufg.sate.desktop.service.EquipamentoService;
import br.ufg.sate.desktop.service.OrdemServicoService;
import br.ufg.sate.desktop.service.ServicoService;
import br.ufg.sate.desktop.service.TecnicoService;
import com.j256.ormlite.support.ConnectionSource;
import java.sql.SQLException;

/** Serviços construídos sobre a mesma fonte SQLite da janela. */
public record ServicosDesktop(ClienteService clientes, EquipamentoService equipamentos,
                              TecnicoService tecnicos, ServicoService catalogo, OrdemServicoService ordens) {
    public static ServicosDesktop criar(ConnectionSource fonte) throws SQLException {
        return new ServicosDesktop(new ClienteService(fonte), new EquipamentoService(fonte),
                new TecnicoService(fonte), new ServicoService(fonte), new OrdemServicoService(fonte));
    }
}
