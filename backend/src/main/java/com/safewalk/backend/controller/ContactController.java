package com.safewalk.backend.controller;

import com.safewalk.backend.dto.ApiDtos.*;
import com.safewalk.backend.model.TrustedContact;
import com.safewalk.backend.model.User;
import com.safewalk.backend.repository.TrustedContactRepository;
import com.safewalk.backend.repository.UserRepository;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/contacts")
public class ContactController {

    private final UserRepository userRepository;
    private final TrustedContactRepository trustedContactRepository;

    public ContactController(UserRepository userRepository, TrustedContactRepository trustedContactRepository) {
        this.userRepository = userRepository;
        this.trustedContactRepository = trustedContactRepository;
    }

    @GetMapping
    public ContactsOverviewResponse getContacts() {
        User commuter = getDemoCommuter();
        List<ContactResponse> contacts = trustedContactRepository.findByUserIdOrderByNameAsc(commuter.getId())
                .stream()
                .map(c -> new ContactResponse(c.getId(), c.getName(), c.getEmail(), c.getPhone()))
                .toList();
        return new ContactsOverviewResponse(commuter.getId(), commuter.getName(), commuter.getEmail(), contacts);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ContactResponse addContact(@Valid @RequestBody CreateContactRequest request) {
        User commuter = getDemoCommuter();
        TrustedContact saved = trustedContactRepository.save(new TrustedContact(
                commuter,
                request.name().trim(),
                request.email().trim(),
                request.phone() != null ? request.phone().trim() : null
        ));
        return new ContactResponse(saved.getId(), saved.getName(), saved.getEmail(), saved.getPhone());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteContact(@PathVariable UUID id) {
        if (!trustedContactRepository.existsById(id)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Trusted contact not found");
        }
        trustedContactRepository.deleteById(id);
    }

    private User getDemoCommuter() {
        return userRepository.findAll().stream()
                .findFirst()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Demo commuter not found"));
    }
}
