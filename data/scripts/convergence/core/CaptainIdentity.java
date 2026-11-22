package data.scripts.convergence.core;

import java.io.Serializable;

/**
 * The original, pre-assimilation identity of a captain. Set once when the
 * captain is first registered and never overwritten by stage changes, so that
 * the person can later be recovered with their name, history and portrait.
 */
public class CaptainIdentity implements Serializable {

    public static final String MALE = "MALE";
    public static final String FEMALE = "FEMALE";

    private static final long serialVersionUID = 1L;

    private final String id;
    private final String firstName;
    private final String lastName;
    private final String gender;
    private final String portraitSetId;
    private final String originalPortrait;
    private final String history;

    public CaptainIdentity(String id, String firstName, String lastName, String gender,
                           String portraitSetId, String originalPortrait, String history) {
        if (id == null || id.length() == 0) {
            throw new IllegalArgumentException("Captain identity needs a stable id");
        }
        this.id = id;
        this.firstName = firstName == null ? "" : firstName;
        this.lastName = lastName == null ? "" : lastName;
        this.gender = FEMALE.equals(gender) ? FEMALE : MALE;
        this.portraitSetId = portraitSetId;
        this.originalPortrait = originalPortrait;
        this.history = history == null ? "" : history;
    }

    public String getId() {
        return id;
    }

    public String getFirstName() {
        return firstName;
    }

    public String getLastName() {
        return lastName;
    }

    public String getFullName() {
        if (lastName.length() == 0) return firstName;
        if (firstName.length() == 0) return lastName;
        return firstName + " " + lastName;
    }

    public String getGender() {
        return gender;
    }

    public boolean isFemale() {
        return FEMALE.equals(gender);
    }

    public String getPortraitSetId() {
        return portraitSetId;
    }

    public String getOriginalPortrait() {
        return originalPortrait;
    }

    public String getHistory() {
        return history;
    }

    public String toString() {
        return getFullName() + " [" + id + "]";
    }
}
