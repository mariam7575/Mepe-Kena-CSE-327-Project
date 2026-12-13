package com.mepekena.mepe_kena.account;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/profile/addresses")
class AddressController {
    private final AddressRepository addresses;

    AddressController(AddressRepository addresses) {
        this.addresses = addresses;
    }

    @GetMapping
    List<SavedAddress> list(@AuthenticationPrincipal SignedInAccount account) {
        return addresses.findAllByUserIdOrderById(account.id()).stream().map(SavedAddress::from).toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    SavedAddress create(@AuthenticationPrincipal SignedInAccount account, @Valid @RequestBody AddressForm form) {
        Address address = new Address(account.id());
        form.applyTo(address);
        return SavedAddress.from(addresses.save(address));
    }

    @PutMapping("/{id}")
    @Transactional
    SavedAddress update(@AuthenticationPrincipal SignedInAccount account, @PathVariable long id,
                        @Valid @RequestBody AddressForm form) {
        Address address = addresses.findByIdAndUserId(id, account.id())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        form.applyTo(address);
        return SavedAddress.from(address);
    }

    @DeleteMapping("/{id}")
    @Transactional
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(@AuthenticationPrincipal SignedInAccount account, @PathVariable long id) {
        if (addresses.deleteByIdAndUserId(id, account.id()) == 0) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
    }

    record AddressForm(
            @NotBlank @Size(max = 100) String recipientName,
            @NotBlank @Size(max = 32) String phoneNumber,
            @NotBlank @Size(max = 255) String streetAddress,
            @NotBlank @Size(max = 100) String city,
            @Size(max = 20) String postalCode
    ) {
        void applyTo(Address address) {
            address.update(recipientName, phoneNumber, streetAddress, city, postalCode);
        }
    }

    record SavedAddress(String id, String recipientName, String phoneNumber, String streetAddress,
                        String city, String postalCode) {
        static SavedAddress from(Address address) {
            return new SavedAddress(address.id().toString(), address.recipientName(), address.phoneNumber(),
                    address.streetAddress(), address.city(), address.postalCode());
        }
    }
}
