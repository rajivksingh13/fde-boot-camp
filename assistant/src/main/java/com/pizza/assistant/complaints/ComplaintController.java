package com.pizza.assistant.complaints;

import java.util.List;
import java.util.UUID;

import com.pizza.assistant.brand.Brands;
import com.pizza.assistant.guard.PersonalData;
import com.pizza.assistant.login.Person;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

/** Takes complaints, and shows them to a manager. The sorting happens later, see ComplaintListener. */
@RestController
@Profile("prices-kafka")
public class ComplaintController {

    static final int MAX_LENGTH = 500;

    public record NewComplaint(String text) {
    }

    public record Taken(String id) {
    }

    public record Decision(Urgency urgency) {
    }

    private final Brands brands;
    private final ComplaintSender sender;
    private final ComplaintStore complaints;

    public ComplaintController(Brands brands, ComplaintSender sender, ComplaintStore complaints) {
        this.brands = brands;
        this.sender = sender;
        this.complaints = complaints;
    }

    @PostMapping("/v1/complaints")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public Taken complain(@RequestBody NewComplaint body, @RequestAttribute(Person.ATTRIBUTE) Person person) {
        String text = body.text() == null ? "" : body.text().strip();
        if (text.isEmpty() || text.length() > MAX_LENGTH) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The text must have 1 to " + MAX_LENGTH + " characters");
        }
        brands.readerOf(person); // the brand must exist
        ComplaintMessage complaint = new ComplaintMessage(
                UUID.randomUUID().toString(), person.brand(), person.id(), PersonalData.hide(text));
        sender.send(complaint);
        return new Taken(complaint.id());
    }

    @GetMapping("/v1/staff/complaints")
    public List<Complaint> all(@RequestAttribute(Person.ATTRIBUTE) Person person) {
        mustBeManager(person);
        return complaints.findAll(person.brand());
    }

    @PostMapping("/v1/staff/complaints/{id}/decision")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void decide(@PathVariable("id") String id, @RequestBody Decision body,
                       @RequestAttribute(Person.ATTRIBUTE) Person person) {
        mustBeManager(person);
        if (body.urgency() == null || body.urgency() == Urgency.REVIEW) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Choose URGENT or NORMAL");
        }
        if (!complaints.decide(id, person.brand(), body.urgency(), person.id())) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "No such complaint for this brand");
        }
    }

    private static void mustBeManager(Person person) {
        if (!person.isManager()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only a manager may do this");
        }
    }

    @ExceptionHandler(ComplaintSender.NotTaken.class)
    public ProblemDetail notTaken() {
        return ProblemDetail.forStatusAndDetail(HttpStatus.SERVICE_UNAVAILABLE,
                "We can't take your complaint right now. Please call the store.");
    }

    @ExceptionHandler(Brands.UnknownBrand.class)
    public ProblemDetail unknownBrand() {
        return ProblemDetail.forStatusAndDetail(HttpStatus.FORBIDDEN, "We don't know this brand");
    }
}
