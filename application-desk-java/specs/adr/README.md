# Java architecture decisions

Decisions shared with the browser app are in [`ApplicationDesk/specs/adr`](../../../ApplicationDesk/specs/adr/README.md).

- [ADR-J001](J001-hexagonal-architecture.md): Hexagonal architecture (ports and adapters)
- [ADR-J002](J002-framework-free-core.md): No framework annotations in domain and application
- [ADR-J003](J003-parity-with-browser-app.md): Parity with the browser app proven by golden tests
- [ADR-J004](J004-shared-prompts.md): Prompts and contracts shared with the browser app
- [ADR-J005](J005-claude-code-cli-adapter.md): Local Claude login through the Claude Code CLI, asked first
- [ADR-J006](J006-json-columns.md): Relational tables with JSON text columns for nested values
- [ADR-J007](J007-virtual-threads.md): Virtual threads for model calls
- [ADR-J008](J008-hybrid-retrieval-default.md): Hybrid retrieval with local hashing embeddings as the default
- [ADR-J009](J009-ragas-in-java.md): RAGAS metrics implemented in Java with versioned judge prompts
- [ADR-J010](J010-exports-in-plain-java.md): PDF, DOCX and ODT exports written in plain Java
- [ADR-J011](J011-one-ui-service-bridge.md): One UI for every host, switched by a service bridge
- [ADR-J012](J012-cognito-ecs-terraform.md): Amazon Cognito, ECS Fargate and Terraform for the cloud deployment
