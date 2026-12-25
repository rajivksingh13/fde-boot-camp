package com.pizza.assistant.tools;

import com.pizza.assistant.documents.Documents;
import com.pizza.assistant.orders.OrderClient;

/**
 * Everything the AI may do for one question of one customer of one brand. A new toolbox is made for each question.
 * To give the AI a new ability, write a class with a @Tool method and add it here and in GeminiModel.
 */
public record Toolbox(OrderTools orders, RefundTools refunds, DocumentTools documents, ToolLog log) {

    public static Toolbox forCustomer(String customer, String brand, OrderClient orders, Documents documents) {
        ToolLog log = new ToolLog();
        return new Toolbox(new OrderTools(orders, customer, log), new RefundTools(orders, customer, log),
                new DocumentTools(documents, brand, log), log);
    }
}
