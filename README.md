# n8n Workflow Validator

A browser-based tool that checks an exported n8n workflow `.json` file for structural problems
before you import it — dangling connections, missing triggers, unreachable nodes, infinite loops,
and more. Everything runs client-side; nothing is uploaded anywhere.

This is a structural check, not a live test against an n8n instance — it can't validate node
parameters (e.g. whether an HTTP Request node's URL is reachable) or credentials.

## Development

```sh
npm install
npm run dev        # start the dev server
npm run test        # run the test suite
npm run lint         # lint
npm run typecheck    # tsc --noEmit
npm run build         # production build
```

## How it works

- `src/validation/rules/*` — pure functions `(workflow, graphInfo) => ValidationIssue[]`, each
  covering one category of check (node fields, connections, triggers, reachability, cycles,
  credentials, node types, metadata).
- `src/validation/graph.ts` — builds the node adjacency list, runs a multi-root BFS from all
  trigger nodes, and detects cycles (Tarjan's SCC) to tell intentional loops (e.g. SplitInBatches)
  apart from infinite ones.
- `src/validation/runValidation.ts` — orchestrates parsing, structural checks, graph building, and
  every rule into one `ValidationReport`.
- `src/hooks/useWorkflowValidation.ts` — the seam between that pure logic and the UI (idle /
  validating / done state machine).

Tests live under `tests/`, mirroring the `src/` structure, plus `tests/fixtures/` (one fixture per
graph-level scenario) and `tests/integration.test.ts` which runs every fixture through the full
pipeline.
