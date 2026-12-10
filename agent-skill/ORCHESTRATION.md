# Orquestração de agentes do VagaFolio

Este guia complementa o ciclo existente em `SKILL.md`. No Copilot, selecione o perfil apropriado em `.github/agents/` para a tarefa; o agente orquestrador ajuda a coordenar o processo, mas não depende de `handoffs`.

## Associação de agentes ao ciclo

| Etapa | Perfil | Resultado esperado |
| --- | --- | --- |
| Planejamento e arquitetura | `vagafolio-planner` | Abordagem, arquivos, tarefas ordenadas com critérios de aceite, pressupostos e riscos. Somente leitura. |
| Implementação | `angular-frontend`, `spring-integrations` ou `docker-builder` | Mudança mínima e restrita ao domínio aprovado, com validação adequada. |
| Verificação | `system-verifier` | Testes e evidências dos critérios; pode criar/editar somente testes. Nunca altera produção. |
| Revisão de segurança | `security-reviewer` | Revisão somente leitura do diff relevante, com achados fundamentados ou escopo revisado sem achados. |
| Correção de defeito | `bug-fixer` | Reprodução, correção de menor diff e teste de regressão dentro do escopo. |
| Sugestões futuras | `improvement-advisor` | Recomendações priorizadas com impacto, esforço e evidências; sem implementação. |
| Coordenação | `vagafolio-orchestrator` | Distribui etapas, confere entregas, supervisiona gates e prepara o relato final. |

O contexto fixo é monorepo Maven com Java 21/Spring Boot 3.4.2 (`core-service`, `ingestion-service`, `ai-matcher-service`, `common-events`), Angular 19/TypeScript 5.6, Docker Compose, PostgreSQL 16 e RabbitMQ 3.13. Passe também a cada agente o pedido, o plano aprovado, restrições, arquivos relevantes e alterações locais que devem ser preservadas.

## Gates de aceite

1. **Plano aprovado:** confirme que os arquivos, sequência, critérios e riscos correspondem ao pedido e não invadem escopo alheio.
2. **Implementação conferida:** confira lista de arquivos e diff. Preserve mudanças locais; rejeite alterações não autorizadas.
3. **Verificação observada:** o verificador fornece comandos executados e saídas/resultados reais. Testes não executados não contam como aprovação; falhas e limitações ficam explícitas.
4. **Segurança conferida:** quando pertinente, a revisão cobre apenas o diff relevante e apresenta evidência, severidade e confiança por achado.
5. **Entrega:** informe resumo, arquivos, validações reais, achados resolvidos/pendentes e próximos passos. Nunca declare teste, build ou correção sem evidência observada.

## Paralelismo

Planejamento precede implementação, e os gates são sequenciais. Só paralelize implementadores quando o plano separar tarefas independentes e seus escopos de arquivos não se sobrepuserem. Após implementação, verificador e revisor de segurança podem trabalhar em paralelo, pois ambos revisam a mesma entrega e não devem alterar produção. O verificador pode mexer em testes; coordene para evitar conflito com outro agente que edite esses mesmos testes.

Não paralelize tarefas que compartilham arquivos, contratos ou decisões ainda não aprovadas. A presença de arquivos sujos exige delimitar o diff de cada tarefa e preservar o trabalho preexistente.

## Fluxo de bugfix e entrega

Para um bug, encaminhe reprodução e evidências ao `bug-fixer`, com arquivos e comportamento esperado. Peça a menor correção e um teste de regressão. Depois, use o `system-verifier` para validar a correção; execute revisão de segurança do diff se o tipo de mudança justificar. Se qualquer gate falhar, envie ao implementador somente os itens objetivos a corrigir e valide novamente. Limite correções e revalidações a três ciclos; ao atingir o limite, pare e reporte o que permanece pendente e por quê.

Ao concluir, liste os arquivos alterados e os comandos com resultados observados. Não faça commit como parte do ciclo, a menos que o usuário peça explicitamente.
