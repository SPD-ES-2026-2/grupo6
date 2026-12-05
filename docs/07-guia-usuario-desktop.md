# Guia de utilização do SATE Desktop

## Abrir a aplicação

Com JDK 21 e Maven 3.9.x, execute na raiz do repositório:

```powershell
mvn -pl desktop-orm javafx:run
```

A partir de `desktop-orm`, use `mvn javafx:run`. O banco padrão é `desktop-orm/data/sate.db` quando se usa o plugin. Para uma demonstração isolada, use um caminho absoluto em uma pasta temporária:

```powershell
$db = Join-Path $env:TEMP ("sate-demo-" + [Guid]::NewGuid() + ".db")
mvn -pl desktop-orm "-Dsate.db.path=$db" javafx:run
```

Reutilize o valor de `$db` na próxima execução para recuperar os registros da demonstração. O banco é inicializado ao abrir. Os dados abaixo são fictícios. A aplicação não insere dados de demonstração automaticamente.

## Cadastros

1. Em **Clientes**, informe nome, CPF, telefone e e-mail e clique em **Salvar**. Pesquise pelo nome exato ou por CPF com ou sem máscara. Selecione uma linha para editar ou excluir.
2. Em **Equipamentos**, escolha o cliente proprietário no seletor. Preencha tipo, marca, modelo e série. Use o filtro por cliente, o campo de série exata ou ambos.
3. Em **Técnicos**, cadastre nome, especialidade, telefone e e-mail. Pesquise por nome ou especialidade.
4. Em **Serviços**, cadastre o nome, a descrição e o preço-base, como `80,00`. Para editar, selecione o serviço. A descrição e o preço atual podem mudar. O valor histórico de uma ordem é preservado.

A seleção na tabela abre o cadastro para edição. O botão **Novo** limpa a seleção. A exclusão pede confirmação e respeita os vínculos de atendimento. O resultado da operação aparece junto ao formulário.

## Atendimento e histórico

1. Em **Ordens de serviço**, expanda **Abrir nova ordem**. Escolha o cliente e um dos seus equipamentos. Informe o problema e, se quiser, já indique o técnico.
2. Selecione a ordem e use **Abrir detalhes** para consultar seu UUID completo, os vínculos e as datas. Atribua o técnico em **Dados gerais**, se ainda necessário.
3. Clique em **Iniciar diagnóstico**. Na aba **Diagnóstico**, registre a descrição. Na aba **Serviços**, selecione o serviço do catálogo e informe a quantidade. A tabela mostra o valor unitário histórico e o subtotal.
4. Clique em **Apresentar orçamento**. A aba **Orçamento** mostra o diagnóstico, os itens e o total. Após a autorização do cliente, clique em **Registrar aprovação** e confirme a operação. Se a composição mudou, use **Visualizar orçamento vigente** e apresente novamente antes de confirmar.
5. Use **Concluir manutenção** e depois **Registrar entrega**. O cancelamento está disponível antes da manutenção e conserva a ordem. A aprovação bloqueia alterações na composição.
6. Em **Histórico de manutenção**, escolha cliente e equipamento. O histórico mostra situação, datas, diagnóstico, valores e serviços. **Abrir detalhes** nessa tela fica em consulta.

## Recursos e registros de verificação

| Tela | Requisitos Desktop | Captura |
| --- | --- | --- |
| Visão geral | Indicadores dos cadastros e atendimentos | [Dashboard](imagens/01-dashboard.png) |
| Clientes | RF01 | [Clientes](imagens/02-clientes.png) |
| Equipamentos | RF02 | [Equipamentos](imagens/03-equipamentos.png) |
| Técnicos | RF03 | [Técnicos](imagens/04-tecnicos.png) |
| Serviços | RF04 | [Catálogo](imagens/05-servicos.png) |
| Ordens e detalhes | RF05–RF06 e RF12 | [Ordens](imagens/06-ordens.png) · [Detalhes](imagens/07-detalhes-ordem.png) |
| Diagnóstico e orçamento | RF07–RF10 | [Diagnóstico](imagens/08-diagnostico.png) · [Orçamento](imagens/09-orcamento.png) |
| Histórico | RF11–RF12 | [Histórico](imagens/10-historico.png) |

As capturas foram geradas a partir das cenas reais do JavaFX, após executar os formulários com dados fictícios. A aprovação registra a autorização informada pelo atendente, sem autenticação do cliente ou trilha separada de auditoria.
