package com.pizza.assistant.ask;

import java.util.function.Consumer;
import java.util.function.Function;

import com.pizza.assistant.model.AiModel;
import com.pizza.assistant.model.Level;

/** A model that says what the test wants. It streams the answer in one piece. */
record TestModel(Function<AiModel.Request, String> answer) implements AiModel {

    @Override
    public Reply answer(Request request) {
        return new Reply(answer.apply(request), "test-" + request.level(), 10);
    }

    @Override
    public Reply sort(String complaint, Level level) {
        throw new UnsupportedOperationException();
    }

    @Override
    public Reply stream(Request request, Consumer<String> onText) {
        Reply reply = answer(request);
        onText.accept(reply.text());
        return reply;
    }
}
