Tell me what is happening with this GitHub pull request and what is stopping it from merging.

Repository: {{repo}}
Pull request: #{{number}} {{title}} ({{url}})
Author: {{author}}
Branch: {{branch}}
Merge state: {{state}}
Review: {{review}}
Checks: {{checks}}

You may read it with `gh pr view {{number}} -R {{repo}}`, `gh pr diff {{number}} -R {{repo}}`, `gh pr checks {{number}} -R {{repo}}`, and failed runs with `gh run view <id> -R {{repo}} --log-failed`.

Reply with: a one-line summary, anything blocking it (quoting the key log lines or review comments) and a suggested next step.
