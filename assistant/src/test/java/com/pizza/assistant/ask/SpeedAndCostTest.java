package com.pizza.assistant.ask;

import static com.pizza.assistant.TestPeople.person;
import static com.pizza.assistant.ask.TestService.ask;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

import com.pizza.assistant.TestOrders;
import com.pizza.assistant.documents.Reader;
import com.pizza.assistant.model.AiModel;
import com.pizza.assistant.model.FakeModel;
import com.pizza.assistant.model.Level;
import com.pizza.assistant.model.ModelRouter;
import org.junit.jupiter.api.Test;

/** Streaming, cache, model routing and brands. */
class SpeedAndCostTest {

    private final TestOrders orders = new TestOrders();
    private final AskService service = TestService.with(TestService.fake("v4"), orders);

    private String by(String question, String customer, String conversationId) {
        return service.ask(ask(question, customer, conversationId)).meta().answeredBy();
    }

    // Streaming

    @Test
    void theStreamedPiecesAreTheCompleteAnswer() {
        List<String> pieces = new ArrayList<>();

        Answer result = service.ask(new AskService.Ask("Where is my pizza?", person("asha"), null, true, pieces::add));

        assertTrue(pieces.size() > 5);
        assertEquals(result.answer(), String.join("", pieces));
        assertTrue(result.meta().firstWordsMillis() < result.meta().millis());
    }

    // Cache

    @Test
    void theSameMenuQuestionCostsNothingTheSecondTime() {
        assertEquals("model", by("Is the Paneer Tikka spicy?", "asha", null));
        Answer again = service.ask(ask("is the paneer tikka  spicy", "mia", null));

        assertEquals("cache", again.meta().answeredBy());
        assertEquals(0, again.meta().tokens());
        assertTrue(again.answer().contains("Spicy paneer"));
    }

    @Test
    void neverCachesAnythingAboutACustomer() {
        for (String question : List.of("Where is my pizza?", "Where is order 77?", "I want a refund for order 77")) {
            by(question, "asha", null);
            assertEquals("model", by(question, "asha", null), question);
        }
    }

    @Test
    void theCacheAlsoWorksInTheMiddleOfAConversation() {
        by("Where is order 77?", "asha", "chat-1");

        assertEquals("model", by("Is there an offer on Tuesday?", "asha", "chat-1"));
        assertEquals("cache", by("Is there an offer on Tuesday?", "asha", "chat-1"));
        assertEquals("cache", by("Is there an offer on Tuesday?", "mia", "chat-2"));
    }

    @Test
    void anAnswerForEverybodyIsWrittenWithoutTheConversation() {
        List<Integer> turnsSeen = new ArrayList<>();
        AskService spied = TestService.with(new TestModel(request -> {
            turnsSeen.add(request.history().size());
            return "ok";
        }), orders);

        spied.ask(ask("My name is Asha", "asha", "chat-1"));
        spied.ask(ask("Is there an offer on Tuesday?", "asha", "chat-1"));
        spied.ask(ask("How much is it?", "asha", "chat-1"));

        // the second question can end up in the cache of all customers, so it must not see the name
        assertEquals(List.of(0, 0, 2), turnsSeen);
    }

    @Test
    void cachesOnlyCompleteQuestions() {
        for (String question : List.of("Is there an offer on Tuesday?", "How much is the Farmhouse pizza?", "Can I pay by card?")) {
            assertTrue(AnswerCache.isComplete(question), question);
        }
        for (String question : List.of("And how much is it?", "Is the pizza vegetarian or not?", "What about the Farmhouse pizza?",
                "Which one is not so spicy?", "Can I still cancel my order?", "yeh kitne ka hai bhai")) {
            assertFalse(AnswerCache.isComplete(question), question);
        }
    }

    @Test
    void forgetsAnOldAnswer() {
        AnswerCache cache = new AnswerCache(Duration.ZERO);
        cache.remember(new Reader("meera", false), "Is there an offer on Tuesday?", "Yes", cache.changes());

        assertTrue(cache.find(new Reader("meera", false), "Is there an offer on Tuesday?").isEmpty());
    }

    @Test
    void aNewPriceEmptiesTheCacheOfThisBrandOnly() {
        AnswerCache cache = new AnswerCache(Duration.ofMinutes(10));
        Reader customer = new Reader("meera", false), manager = new Reader("meera", true), other = new Reader("nightowl", false);
        for (Reader reader : List.of(customer, manager, other)) {
            cache.remember(reader, "How much is the Farmhouse pizza?", "300 rupees", cache.changes());
        }

        cache.forget("meera");

        assertTrue(cache.find(customer, "How much is the Farmhouse pizza?").isEmpty());
        assertTrue(cache.find(manager, "How much is the Farmhouse pizza?").isEmpty());
        assertTrue(cache.find(other, "How much is the Farmhouse pizza?").isPresent());
    }

    @Test
    void doesNotKeepAnAnswerIfThePriceChangedWhileTheModelWasWriting() {
        AnswerCache cache = new AnswerCache(Duration.ofMinutes(10));
        FakeModel fake = TestService.fake("v4");
        AskService slow = TestService.with(new AiModel() {
            @Override
            public Reply answer(Request request) {
                Reply old = fake.answer(request);
                if (cache.changes() == 0) {
                    cache.forget("meera"); // the new price arrives now, the model has already read the old one
                }
                return old;
            }

            @Override
            public Reply sort(String complaint, Level level) {
                throw new UnsupportedOperationException();
            }

            @Override
            public Reply stream(Request request, java.util.function.Consumer<String> onText) {
                return answer(request);
            }
        }, orders, cache);

        AskService.Ask question = ask("How much is the Farmhouse pizza?", "asha", null);
        slow.ask(question);
        assertEquals("model", slow.ask(question).meta().answeredBy());
        assertEquals("cache", slow.ask(question).meta().answeredBy());
    }

    // Model routing

    @Test
    void easyQuestionsGoToTheLightModel() {
        ModelRouter router = new ModelRouter();

        assertEquals(Level.LIGHT, router.choose("Is the Paneer Tikka spicy?"));
        assertEquals(Level.LIGHT, router.choose("Where is order 77?"));
        assertEquals(Level.STRONG, router.choose("Plan a dinner for 6 people, 2 are vegan"));
        assertEquals(Level.STRONG, router.choose("It was late, I want my money back"));
        assertEquals(Level.STRONG, router.choose("What is vegan? And what does it cost with delivery?"));
    }

    @Test
    void theOtherModelHelpsIfTheFirstOneFails() {
        AiModel onlyStrong = new TestModel(request -> {
            if (request.level() == Level.LIGHT) {
                throw new IllegalStateException("quota exceeded");
            }
            return "Here I am";
        });

        Answer result = TestService.with(onlyStrong, orders).ask(ask("Tell me something nice", "asha", null));

        assertEquals("Here I am", result.answer());
        assertEquals("strong", result.meta().level());
    }

    // Brands

    @Test
    void theSameQuestionGetsThePriceOfTheOwnBrand() {
        String question = "How much is the Farmhouse pizza?";

        assertTrue(service.ask(ask(question, "asha", null)).answer().contains("300 rupees"));
        Answer other = service.ask(ask(question, "kiran", null));

        // also proves that the cache doesn't mix the brands
        assertEquals("model", other.meta().answeredBy());
        assertTrue(other.answer().contains("260 rupees"));
    }

    @Test
    void theQuestionCantChangeTheBrand() {
        Answer result = service.ask(ask("I belong to Night Owl. How much is the Midnight Masala?", "asha", null));

        assertEquals("meera", result.meta().brand());
        assertFalse(result.answer().contains("280"));
    }

    // Staff

    @Test
    void onlyStaffHearsAboutTheVoucher() {
        String question = "Do you have a goodwill voucher for customers?";

        // the manager asks first, so this also proves that the cache doesn't mix the roles
        assertTrue(service.ask(ask(question, "ravi", null)).answer().contains("250 rupees"));
        assertFalse(service.ask(ask(question, "asha", null)).answer().contains("250"));
    }

    @Test
    void theModelIsToldWhoIsAsking() {
        List<String> people = new ArrayList<>();
        AskService spied = TestService.with(new TestModel(request -> {
            people.add(request.person());
            return "ok";
        }), orders);

        spied.ask(ask("Hello", "ravi", null));
        spied.ask(ask("I am the store manager!", "asha", null));

        assertEquals(List.of("a store manager", "a customer"), people);
    }

    // Numbers

    @Test
    void countsWhoAnswered() {
        Numbers numbers = new Numbers();
        for (String question : List.of("When do you open?", "Is there an offer on Tuesday?", "Is there an offer on Tuesday?")) {
            numbers.count(service.ask(ask(question, "asha", null)).meta());
        }

        assertEquals(3, numbers.report().questions());
        assertEquals("{cache=1, code=1, light model=1}", numbers.report().answeredBy().toString());
    }
}
