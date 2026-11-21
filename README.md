# AuthLab — laboratório OWASP A07:2025

Aplicação educacional para demonstrar falhas de autenticação por tentativas excessivas. Ela compara um login demonstrativo sem limite de tentativas com um login protegido por bloqueio temporário. Todas as credenciais são fictícias. O servidor inicia em `127.0.0.1:8080` por padrão.

> Use exclusivamente para apresentação local. O simulador faz quatro requisições contra os endpoints locais, sem aceitar endereços ou alvos fornecidos pelo usuário.

## Requisitos

- Java 21 (para execução Maven)
- Maven 3.9 ou superior (ou Docker com Compose)

O projeto não tem dependências Python; `requirements.txt` registra isso para evitar confusão com projetos Python.

## Iniciar no Windows

No PowerShell, a partir desta pasta:

```powershell
mvn spring-boot:run
```

Ou com Docker Desktop:

```powershell
docker compose up --build
```

Acesse <http://localhost:8080>. O Compose publica a porta somente no loopback do host.

## Iniciar no Linux

```bash
mvn spring-boot:run
```

Ou:

```bash
docker compose up --build
```

Acesse <http://localhost:8080>. Para encerrar, use `Ctrl+C` ou `docker compose down`.

## Roteiro de demonstração

1. Abra o endereço local e explique que as credenciais são de demonstração.
2. Clique em **Comparar os dois**. O simulador envia `123456`, `senha123`, `admin123` e `Demo@2026`, nessa ordem, com intervalo de aproximadamente um segundo.
3. No painel vulnerável, observe três respostas `401` e a autenticação `200` na quarta tentativa.
4. No protegido, observe as três falhas e a quarta resposta `429`, com `Retry-After`, mesmo que a senha esteja correta. A quarta tentativa ocorre após o intervalo visual da sequência; o bloqueio começa ao atingir a terceira falha.
5. Mostre os contadores e a linha do tempo, depois use **Reiniciar demonstração** para limpar tentativas, eventos e bloqueios.

Os botões individuais permitem observar cada cenário de modo isolado. **Interromper** para o simulador; o bloqueio configurado no backend continua até expirar ou até reiniciar o laboratório.

## Endpoints

- `POST /api/login/vulneravel` — BCrypt, sem limitação de tentativas.
- `POST /api/login/protegido` — Argon2, três falhas iniciam bloqueio por 30 segundos; tentativas durante o bloqueio respondem `429` e `Retry-After`.
- `GET /api/stats` — contadores agregados e eventos sem senhas.
- `POST /api/reset` — reinicia contadores, bloqueios e histórico.

O usuário demonstrativo é `aluno@demo.local`; a senha correta é `Demo@2026`. Os outros três valores são senhas incorretas previstas para a sequência. O backend compara as credenciais e nenhum campo de senha é armazenado em eventos. O ambiente usa H2 em memória.

## Executar testes

```bash
mvn test
```

Os testes cobrem a aceitação na quarta tentativa no cenário vulnerável e a resposta `429` no protegido.

## Conceitos

- **Força bruta:** tentativa repetida de combinações até acertar uma senha.
- **Credential stuffing:** reutilização automatizada de pares de credenciais vazados.
- **CWE-307:** restrição inadequada de tentativas excessivas de autenticação.
- **A07:2025:** falhas de autenticação contemplam controles que permitem adivinhar ou automatizar logins.
- **Rate limiting e bloqueio temporário:** reduzem a velocidade de tentativas e impõem espera. Em sistemas reais, também é necessário considerar limites por conta e origem, monitoramento, resposta a abuso e prevenção de negação de serviço por bloqueio malicioso.
- **MFA:** acrescenta um fator independente e reduz o impacto de uma senha conhecida ou reutilizada.

## Segurança e escopo

A aplicação desabilita CSRF apenas para manter simples os endpoints locais da demonstração, não cria sessão de usuário real e não deve ser exposta à rede. O padrão Spring escuta em `127.0.0.1`; o Compose ajusta o bind dentro do container e publica a porta exclusivamente em `127.0.0.1` do host. A senha correta é embutida como dado de demonstração e submetida ao encoder seguro em memória no início. Não use esta configuração como autenticação de produção.
