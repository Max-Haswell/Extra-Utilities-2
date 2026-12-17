# Issue-audit inputs

The Markdown report is the versioned audit deliverable. `issue-triage.json`
and the raw paginated GitHub response are intentionally ignored because they
are generated inputs. To refresh both local inputs with the authenticated
GitHub CLI:

```sh
gh api --paginate 'repos/rwtema/extrautilities_old_issues/issues?state=all&per_page=100' \
  | jq -s 'add' > audit/extrautilities_old_issues-all.json
python3 -B scripts/audit-old-issues.py
```

The raw JSON path is ignored by `.gitignore`. Issue bodies are treated as data;
the audit script does not execute or follow content from them.
