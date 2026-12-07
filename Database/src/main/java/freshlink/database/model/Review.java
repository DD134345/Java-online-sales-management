package freshlink.database.model;

import java.time.LocalDateTime;

/**
 * A product review with 1 to 5 stars. reviewerName is only filled when it is read.
 *
 * Database tier (tier 3), model class. One Review object = one row of the table reviews.
 * ProductController creates a new Review when a customer rates a delivered product, and
 * ReviewDAO saves it; when reviews are read, ReviewDAO joins the table users to fill reviewerName.
 *
 * OOP concepts shown: encapsulation (private fields + getters) and a helper method (getStars)
 * that turns the number into the text shown on the screen.
 */
public class Review {

    private int productId;          // the product that is reviewed
    private int userId;             // the customer who wrote the review
    private String reviewerName;    // full name of the customer (null when a new review is created)
    private int rating;             // 1 to 5 stars (the database has CHECK rating BETWEEN 1 AND 5)
    private String comment;         // the text of the review (may be null)
    private LocalDateTime createdAt; // when it was written (null for a new review: the database sets it)

    /**
     * Creates a review object.
     *
     * @param productId    reviewed product
     * @param userId       author
     * @param reviewerName author name, or null for a new review
     * @param rating       stars 1..5
     * @param comment      text (may be null)
     * @param createdAt    time written, or null for a new review
     */
    public Review(int productId, int userId, String reviewerName, int rating, String comment, LocalDateTime createdAt) {
        // copy every parameter into its private field
        this.productId = productId;
        this.userId = userId;
        this.reviewerName = reviewerName;
        this.rating = rating;
        this.comment = comment;
        this.createdAt = createdAt;
    }

    /**
     * E.g. "●●●●○ 4/5" for 4 stars.
     *
     * @return the rating drawn with full and empty circles, followed by the number
     */
    public String getStars() {
        String stars = "";
        // positions 1..5: a full circle while i is not bigger than the rating, then empty circles
        for (int i = 1; i <= 5; i++) {
            stars += (i <= rating) ? "●" : "○";   // ternary operator chooses the symbol
        }
        // add the number, e.g. " 4/5"
        return stars + " " + rating + "/5";
    }

    // ---- Getters (encapsulation: the fields are private) ----
    /** Getter: returns productId: the product that is reviewed. */
    public int getProductId() { return productId; }
    /** Getter: returns userId: the customer who wrote the review. */
    public int getUserId() { return userId; }
    /** Getter: returns reviewerName: full name of the customer (null when a new review is created). */
    public String getReviewerName() { return reviewerName; }
    /** Getter: returns rating: 1 to 5 stars (the database has CHECK rating BETWEEN 1 AND 5). */
    public int getRating() { return rating; }
    /** Getter: returns comment: the text of the review (may be null). */
    public String getComment() { return comment; }
    /** Getter: returns createdAt: when it was written (null for a new review: the database sets it). */
    public LocalDateTime getCreatedAt() { return createdAt; }
}
