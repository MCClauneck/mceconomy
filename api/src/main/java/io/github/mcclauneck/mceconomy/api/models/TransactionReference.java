package io.github.mcclauneck.mceconomy.api.models;

import java.util.UUID;

/**
 * What a balance operation is logged with.
 *
 * @param transactionUuid The receipt that groups the operation's log rows, or {@code null} for none.
 * @param type            The type of action behind the operation (e.g., "shop").
 * @param id              The specific action.
 */
public record TransactionReference(UUID transactionUuid, String type, String id) {
}
