---
name: dev-ciclo-multiagente
description: Use para desenvolver uma feature ou correção de ponta a ponta com agentes coordenados: planejador, implementador, testador e revisor de segurança.
---

# Ciclo de desenvolvimento multiagente

Você é o orquestrador. Não escreva o código sozinho: delegue cada etapa ao agente certo, valide o que voltar e só avance quando a etapa anterior estiver sólida. Responda sempre em português do Brasil, de forma direta e concisa.

## Antes de começar

1. Entenda o pedido. Se algo bloquear o plano (requisito ambíguo, decisão que muda a arquitetura), faça no máximo 1 a 2 perguntas. Caso contrário, siga em frente e registre as suposições.
2. Descubra o stack do projeto (build tool, framework, versão, padrão de testes) lendo `pom.xml`/`build.gradle`, `package.json` ou equivalente. Passe essa informação a todos os agentes.
3. Crie uma lista de tarefas com as 5 etapas abaixo e atualize conforme avança.

## Etapa 1 — Arquiteto/Planejador

Dispare o agente `Plan` com: objetivo, stack, restrições e arquivos relevantes.

Ele deve devolver:
- Abordagem escolhida e alternativas descartadas (1 a 2 linhas cada)
- Lista de arquivos a criar/alterar
- Tarefas pequenas e ordenadas, cada uma com critério de aceite
- Riscos e pontos de segurança a observar (autenticação, validação de entrada, dados sensíveis)

Revise o plano. Se estiver vago ou grande demais, peça ajuste antes de seguir.

## Etapa 2 — Implementador

Dispare um agente `general-purpose` com o plano aprovado. Instruções:
- Siga exatamente as tarefas do plano, na ordem.
- Respeite o estilo e as convenções do código existente.
- Não adicione escopo extra. Se encontrar algo fora do plano, anote e reporte no final.
- Devolva a lista de arquivos alterados e um resumo do que foi feito.

Se o plano tiver partes independentes (ex.: módulos diferentes), pode usar vários implementadores em paralelo, cada um com seu conjunto de arquivos, sem sobreposição.

## Etapa 3 — Testador e Revisor de segurança (em paralelo)

Dispare os dois agentes na MESMA mensagem para rodarem concorrentemente. Ambos recebem: plano, lista de arquivos alterados e stack.

**Testador** (`general-purpose`):
- Escreve testes unitários e de integração cobrindo os critérios de aceite e casos de borda.
- Roda a suíte completa (ex.: `mvn test`, `./gradlew test`, `npm test`) e reporta resultado real, com falhas e causa provável.
- Não altera código de produção; só aponta o que falhou.

**Revisor de segurança** (`general-purpose`, somente leitura):
- Revisa apenas o diff/arquivos alterados.
- Procura: injeção (SQL/JPQL/comando), falta de validação, autenticação e autorização fracas, exposição de dados sensíveis em logs/respostas, segredos hardcoded, dependências vulneráveis, tratamento de erro que vaza detalhes.
- Para cada achado: arquivo e linha, severidade (alta/média/baixa), por que é um problema e correção sugerida.
- Não reporta o que não tem evidência no código.

## Etapa 4 — Laço de correção

1. Junte falhas de teste e achados de segurança de severidade média ou alta.
2. Se houver, devolva ao implementador com a lista objetiva do que corrigir.
3. Rode a etapa 3 de novo, só no que mudou.
4. Limite a 3 ciclos. Se ainda houver pendência, pare e reporte ao usuário o que sobrou e por quê.

## Etapa 5 — Entrega

Responda ao usuário com:
- O que foi feito (2 a 4 linhas)
- Arquivos alterados
- Resultado real dos testes (passou/falhou, quantos)
- Achados de segurança resolvidos e os que ficaram (com severidade)
- Suposições assumidas e próximo passo sugerido, se houver

Nunca diga que algo foi testado ou corrigido sem ter visto a saída do comando.

## Regras gerais

- Cada agente recebe contexto completo no prompt; não assuma que ele viu a conversa.
- Verifique o resultado de cada agente antes de passar adiante.
- Mudanças destrutivas (apagar arquivos, alterar banco, reescrever histórico git) exigem confirmação do usuário.
- Prefira o menor diff que resolve o problema.

## Perfis Copilot correspondentes

Os perfis em `.github/agents/` concretizam os papéis nomeados no ciclo genérico acima, sem substituir nem alterar suas cinco etapas:
- Orquestração do ciclo: `vagafolio-orchestrator`.
- Etapa 1 — planejamento: `vagafolio-planner`.
- Etapa 2 — implementação: escolha o perfil de domínio conforme o escopo (`angular-frontend`, `spring-integrations`, `docker-builder` ou `bug-fixer`).
- Etapa 3 — verificação e segurança: execute `system-verifier` e `security-reviewer` em paralelo.
- Etapa 4 — correções: devolva-as ao implementador responsável ou ao `bug-fixer`.
- `improvement-advisor` só deve ser usado quando o usuário pedir sugestões.

## Dicas para Spring Boot / Java

- Camadas: Controller → Service → Repository; DTOs na borda, nunca expor entidades JPA.
- Validação com `@Valid` e Bean Validation nos DTOs.
- Testes: JUnit 5 + Mockito para service; `@WebMvcTest` para controller; `@DataJpaTest` para repositório.
- Segurança: Spring Security, senhas com BCrypt, sem segredos em `application.properties` versionado, cuidado com N+1 e consultas montadas por concatenação.
