# SentinelLab — OWASP A09:2025

Laboratório acadêmico para demonstrar **falhas de registro e alerta de segurança**. O painel compara dois sistemas de login com a mesma validação: o vulnerável não mantém eventos de auditoria; o corrigido registra falhas estruturadas e detecta uma sequência suspeita. A correção deste exercício melhora visibilidade e resposta, sem bloqueio automático.

> Ambiente exclusivamente educacional. O app escuta em `127.0.0.1:8080`. O simulador só envia requisições à própria aplicação. Não use senhas ou tokens reais.

## Requisitos

- Java 21
- Maven 3.9+ (ou use o Maven Wrapper incluído)
- Para Compose: Docker Engine/Desktop com suporte a `docker compose`

## Execução

Windows PowerShell ou Prompt de Comando:

```powershell
.\mvnw.cmd spring-boot:run
```

Linux/macOS:

```bash
chmod +x mvnw
./mvnw spring-boot:run
```

O wrapper baixa Maven 3.9.9 na primeira execução e mantém a distribuição no cache do usuário. Requer Java 21 instalado e acesso à internet na primeira execução. Acesse <http://localhost:8080>.

Com Docker Compose:

```bash
docker compose up --build
```

A porta publicada é vinculada a `127.0.0.1` no host. Para parar: `docker compose down`.

## Roteiro para o seminário

1. Apresente o aviso de laboratório local e os dois painéis.
2. Clique **Executar comparação**. O navegador envia seis credenciais fixas inválidas em sequência a cada endpoint (12 requisições no total).
3. Confirme HTTP 401 em todas as tentativas dos dois cenários.
4. No vulnerável, observe que o histórico visual mostra as respostas, mas o dashboard permanece sem eventos de auditoria ou alertas persistidos.
5. No corrigido, observe seis eventos `AUTH_FAILURE`. Ao atingir a quinta falha dentro de 60 segundos, aparece um alerta `BRUTE_FORCE_SUSPECTED`, severidade `HIGH`; a sexta tentativa continua sendo aceita pelo endpoint como tentativa normal e também retorna HTTP 401.
6. Use **Reconhecer alerta** para registrar a ação de resposta e **Reiniciar** para zerar o estado da demonstração.

### Testar o honeytoken

Use o cartão **Detecção de ameaças · Honeypot**. O token de demonstração `honeytoken-demo-a09-2026` é uma identidade-isca que não participa do fluxo normal. **Simular uso do Honeypot** envia uma requisição local; o backend nega com HTTP 403, grava `HONEYTOKEN_ACCESSED` e cria o alerta `HONEYTOKEN_TRIGGERED` com severidade `HIGH`. O valor do token nunca é salvo no banco nem escrito no log; somente um identificador genérico da isca é registrado. O sinal tem baixa chance de falso positivo porque nenhum fluxo legítimo deve usar essa identidade.

Os formulários de login de ambos os painéis também enviam requisições reais. A conta demonstrativa é `aluno@demo.local`, senha `Demo@2026`. Não use qualquer senha pessoal. O simulador usa apenas valores inválidos fixos.

## Endpoints

- `POST /api/login/vulneravel` e `POST /api/login/protegido` recebem JSON `{ "email": "...", "password": "..." }`.
- `POST /api/honeytoken/use` simula acesso ao token-isca local; uma correspondência exata é negada com `403`, auditada e alertada.
- `GET /api/dashboard` retorna contadores, eventos e alertas.
- `POST /api/alerts/{id}/acknowledge` reconhece um alerta.
- `POST /api/reset` limpa eventos, alertas, janelas de detecção e contadores.

Em ambos os logins, a senha demonstrativa é verificada por Argon2. Requisições inválidas respondem `401`. O sistema vulnerável não grava falhas. No corrigido, cada falha produz um evento `AUTH_FAILURE`; cinco falhas no período móvel de 60 segundos geram um único alerta `BRUTE_FORCE_SUSPECTED` de severidade `HIGH` por janela. O monitor não interrompe nem bloqueia novas autenticações.

O H2 é em memória e o histórico persistido dura apenas até reiniciar a aplicação. Eventos estruturados vão para o banco e para o logger `SECURITY_AUDIT`. Os campos de auditoria não incluem senha, token ou corpo da requisição; apenas `demo-account`, tipo, severidade, status HTTP e horário. Os indicadores agregam tentativas dos dois cenários; a trilha detalhada existe somente no corrigido.

## Testes

```bash
./mvnw test
```

No Windows:

```powershell
.\mvnw.cmd test
```

Os testes JUnit 5 / Spring Boot verificam HTTP 401 nos dois endpoints, ausência de auditoria no vulnerável, seis eventos e um alerta HIGH no corrigido, reconhecimento do alerta e acionamento seguro do honeytoken.

## Princípio educacional

A A09 trata de falhas que impedem detecção e resposta: sem registro consistente e alertas, atividade maliciosa pode permanecer despercebida. O laboratório registra os fatos necessários para investigação, correlaciona falhas em janela de tempo e oferece um fluxo explícito de reconhecimento. Em produção, logs precisam de retenção, acesso restrito, integridade, proteção contra injeção e encaminhamento seguro para monitoramento centralizado.

## Verificação deste workspace

### Verificação realizada

- `.\mvnw.cmd test`: 6 testes executados, 0 falhas e 0 erros.
- Teste no navegador em `http://localhost:8080`: seis tentativas por cenário produziram 12 respostas HTTP 401, seis eventos `AUTH_FAILURE`, um alerta `BRUTE_FORCE_SUSPECTED` HIGH e reconhecimento funcionando. O honeytoken respondeu 403 e gerou um evento `HONEYTOKEN_ACCESSED` e um alerta `HONEYTOKEN_TRIGGERED` HIGH.
- A quinta falha gera o alerta; a sexta continua sem bloqueio automático.



