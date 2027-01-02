# Changelog: 3.11.0

**Released:** 2027-01-02

## Added

- The AI can create, edit and delete a currency: `economy_create_currency`, `economy_edit_currency` and `economy_delete_currency`. They are for operators, ask for a confirmation and count at once.
- `saveCurrency` and `removeCurrency` for other plugins.

## Changed

- A currency that is not in the settings can no longer be used. Its balances stay stored and come back when you add it again.
- Needs MCLibs 0.18.0.

## Upgrading

Stop the server, replace the jar and start it.
