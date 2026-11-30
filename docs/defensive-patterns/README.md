# Defensive patterns

English | [中文](README.zh.md)

This directory holds the defect classes this repository has shipped, written so a review can apply them to a diff.

## What a rule contains

Every rule has six parts in a fixed order: an imperative name, the defect class it prevents, the criterion a reviewer applies, what is not a violation and who may approve an exception, a positive example, and a negative example with its symptom and reproduction conditions.

## When a rule may enter

A rule enters only after a defect of that class has landed here at least once and its first occurrence cites the review item that recorded it in `docs/engineering-review.md`; a rule without that evidence is deleted, not softened.

## Adding a rule

Add the rule to `general.md` with all six parts, give it a negative example a reviewer can check against the diff, and land the pair of the page in the same change. A criterion that cannot be applied to a diff does not enter.

Rules a gate can decide move into `scripts/verify-*.ts`; the rule text stays here and the gate header quotes it.
