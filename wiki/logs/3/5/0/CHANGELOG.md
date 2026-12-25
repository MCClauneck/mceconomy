# Changelog: 3.5.0

**Released:** 2026-12-25

Fixes from a security check of the plugin. The most important one: money can no longer appear twice when the central server is busy.

## Fixed

- With the central server, a payment is one request with its own number. When the answer is lost, MCEconomy sends the same request again, and the server counts it once. Before, a player could sell an item and get both the money and the item.
- With the central server, two game servers that change one balance at the same time no longer overwrite each other. Spent money cannot come back.
- When MySQL or PostgreSQL loses the connection at the last step, MCEconomy looks whether the payment was stored before it reports a failure.
- Stopping the server waits at most 10 seconds for payments that are still running.
- Repeating `/balance` quickly starts no second read, and reading a balance writes nothing.
- `/pay` and its tab completion no longer show hidden players.
- On MongoDB, two servers that start together no longer create the same currency twice.

## Changed

- An unknown `database.type` stops the plugin with a clear message. Before, a typing mistake opened a new, empty economy.
- MySQL and PostgreSQL connections are encrypted when the database can do it. The new key `ssl: true` also checks its certificate.
- The central server must have an `https` address, unless it runs on the same machine. An issued key (`mcc_...`) signs each request and is never sent.

## Upgrading

Needs MCLibs 0.7.0 or newer. Update MCLibs first, then replace the jar and restart.
With `database.type: central`, update the central server to 1.1.0 at the same time. An older one refuses every payment.
