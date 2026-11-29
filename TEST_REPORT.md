# Relatório de testes

## Execução

- `mvn package`: BUILD SUCCESS — 34 testes, 33 aprovados, nenhuma falha/erro; 1 teste PostgreSQL ignorado.
- `docker compose config --quiet`: configuração válida usando somente os valores de desenvolvimento local.

## Limitações

O teste PostgreSQL/Testcontainers foi ignorado porque o daemon Docker não está disponível. Portanto, as migrations Flyway e a validação do mapeamento Hibernate ainda precisam ser executadas contra PostgreSQL 16+ antes da homologação. Os testes Mercado Pago validam cifra de tokens, assinatura HMAC, verificação do pagamento canônico e criação de sessões por pedido de vendedor; não houve conexão OAuth nem transação real, pois credenciais e contas de homologação não estão disponíveis.

A integração Correios implementa cotação nacional por Preço e Prazo, com token central em cache por instância, timeout configurável, CEP de origem da loja e embalagem explicitamente configurada. Os testes atuais cobrem validação de dados e mapeamento da cotação, não chamadas reais: credenciais/contrato não foram fornecidos. Etiquetas e rastreamento ainda aguardam a especificação CWS autorizada. E-mail segue sem provedor configurado.
