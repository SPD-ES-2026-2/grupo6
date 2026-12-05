# Introdução

## Contextualização

Uma assistência técnica acompanha clientes, equipamentos eletrônicos, técnicos e reparos. O atendimento reúne informações desde o relato inicial até a entrega, passando pelo diagnóstico, pela aprovação e pelos serviços executados.

## Problema

Registros dispersos dificultam localizar o histórico por equipamento, reconstruir o andamento do atendimento e consultar os valores cobrados. A operação interna e o acompanhamento de solicitações também exigem formas distintas de acesso aos dados.

## Justificativa e motivação

Um sistema que mantenha as relações entre os registros permite recuperar o histórico, preservar preços praticados e acompanhar a situação das ordens. O cenário oferece um domínio comum para estudar como persistência relacional e documental representam os mesmos vínculos e como aplicações heterogêneas podem sincronizar dados.

## Proposta de solução

O SATE terá uma aplicação desktop para os funcionários, uma API REST para solicitação e acompanhamento e, na segunda entrega acadêmica, um integrador de eventos. O desktop persistirá dados em SQLite por ORMLite e a API usará MongoDB por Spring Data MongoDB.
