# Issue-audit inputs

The Markdown reports are the versioned audit deliverables. The raw paginated
GitHub responses and normalized JSON plans are intentionally ignored because
they are generated inputs. To refresh the complete and open-only reports with
the authenticated GitHub CLI:

```sh
gh api --paginate 'repos/rwtema/extrautilities_old_issues/issues?state=all&per_page=100' \
  | jq -s 'add' > audit/extrautilities_old_issues-all.json
gh api --paginate 'repos/rwtema/extrautilities_old_issues/issues?state=open&per_page=100' \
  | jq -s 'add' > audit/extrautilities_old_issues-open.json
python3 -B scripts/audit-old-issues.py
python3 -B scripts/plan-open-issues.py
```

The raw JSON paths and normalized plan paths are ignored by `.gitignore`.
Issue bodies are treated as data; the audit scripts do not execute or follow
content from them.
