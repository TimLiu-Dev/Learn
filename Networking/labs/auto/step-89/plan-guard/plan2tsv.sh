#!/bin/sh
# Usage: sh plan2tsv.sh tfplan > plan.tsv   (uses tofu; set TF=terraform to use Terraform)
# One line per resource change: type <TAB> name <TAB> actions (comma-joined JSON-plan actions)
${TF:-tofu} show -json "$1" | jq -r '.resource_changes[] | [.type, .name, (.change.actions | join(","))] | @tsv'
