package com.fintech.urls.util;

import org.springframework.stereotype.Component;

/**
 * Thread-safe Base62 encoder/decoder.
 *
 * <p>Converts auto-incrementing 64-bit {@code Long} primary keys into compact
 * Base62 short codes using the alphabet {@code [0-9a-zA-Z]}. All state is
 * either {@code static final} or held on the stack, so this class is
 * inherently thread-safe and lock-free.
 *
 * <p>Why Base62 (defended in ARCHITECTURE_DEFENSE.md):
 * <ul>
 *   <li>Deterministic 1-to-1 mapping (no collision resolution loop).</li>
 *   <li>URL-safe: no {@code +, /, =} padding as with Base64.</li>
 *   <li>7 chars encode ~3.5 trillion IDs (62^7).</li>
 * </ul>
 */
@Component
public final class Base62Encoder {

    private static final String ALPHABET =
            "0123456789abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ"; // 62 chars, URL-safe, no padding
    private static final int BASE = ALPHABET.length(); // 62

    /**
     * Encodes a non-negative long ID into a Base62 string.
     *
     * @param id non-negative primary key 
     * @return Base62 short code (min length 1)
     * @throws IllegalArgumentException if id is negative
     */
    public String encode(long id) {
        if (id < 0) { // validate input to ensure the ID is non-negative
            throw new IllegalArgumentException("ID must be non-negative: " + id);
        }
        if (id == 0) { // special case for ID 0, which maps to the first character in the alphabet
            return String.valueOf(ALPHABET.charAt(0));
        }
        // StringBuilder is local => thread-safe by scope, faster than String concat.
        StringBuilder sb = new StringBuilder();
        while (id > 0) {
            sb.append(ALPHABET.charAt((int) (id % BASE)));
            id /= BASE;
        }
        return sb.reverse().toString();
    }

    /**
     * Decodes a Base62 short code back into its numeric ID.
     *
     * @param shortCode Base62 string
     * @return original long ID
     */
    public long decode(String shortCode) {
        if (shortCode == null || shortCode.isEmpty()) {
            throw new IllegalArgumentException("shortCode must not be empty");
        }
        long id = 0L;
        for (int i = 0; i < shortCode.length(); i++) { // iterate over each character in the short code
            int digit = ALPHABET.indexOf(shortCode.charAt(i));
            if (digit < 0) {
                throw new IllegalArgumentException("Illegal Base62 char: " + shortCode.charAt(i));
            }
            id = id * BASE + digit;
        }
        return id;
    }

    //dry run
    // ENCODE 72:

    // 72 % 62 = 10 → 'a'
    // 72 / 62 = 1

    // 1 % 62 = 1  → '1'
    // 1 / 62 = 0

    // Generated: "a1"
    // Reverse:   "1a"


    // DECODE "1a":

    // '1' = 1
    // id = 0 * 62 + 1  = 1

    // 'a' = 10
    // id = 1 * 62 + 10 = 72
}
