Tell me what happened in this GitHub Actions run.

Repository: {{repo}}
Workflow: {{workflow}}
Title: {{title}}
Branch: {{branch}}
Event: {{event}}
Result: {{result}}
Run: {{url}}

Read it with `gh run view {{runId}} -R {{repo}}` and, if it failed, the failed steps' logs with `gh run view {{runId}} -R {{repo}} --log-failed`.

Reply with: a one-line summary, the root cause quoting the key log lines if it failed, and a suggested fix.
