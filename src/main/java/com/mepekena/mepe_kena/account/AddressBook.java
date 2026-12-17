package com.mepekena.mepe_kena.account;

import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Lets checkout look up one of the customer's saved addresses as a single line of text. */
@Service
public class AddressBook {

    private final AddressRepository addresses;

    AddressBook(AddressRepository addresses) {
        this.addresses = addresses;
    }

    /** "Name, phone, street, city postcode" for the customer's own address, or empty if it isn't theirs. */
    @Transactional(readOnly = true)
    public Optional<String> deliveryLine(long userId, long addressId) {
        return addresses.findByIdAndUserId(addressId, userId).map(a -> Stream.of(
                        a.recipientName(), a.phoneNumber(), a.streetAddress(),
                        a.postalCode() == null ? a.city() : a.city() + " " + a.postalCode())
                .collect(Collectors.joining(", ")));
    }
}
