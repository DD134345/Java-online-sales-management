package freshlink.database.model;

import java.time.LocalDateTime;

/** A product review with 1 to 5 stars. reviewerName is only filled when it is read. */
public class Review {

    private int productId;
    private int userId;
    private String reviewerName;
    private int rating;
    private String comment;
    private LocalDateTime createdAt;

    public Review(int productId, int userId, String reviewerName, int rating, String comment, LocalDateTime createdAt) {
        this.productId = productId;
        this.userId = userId;
        this.reviewerName = reviewerName;
        this.rating = rating;
        this.comment = comment;
        this.createdAt = createdAt;
    }

    /** E.g. "●●●●○ 4/5" for 4 stars. */
    public String getStars() {
        String stars = "";
        for (int i = 1; i <= 5; i++) {
            stars += (i <= rating) ? "●" : "○";
        }
        return stars + " " + rating + "/5";
    }

    public int getProductId() { return productId; }
    public int getUserId() { return userId; }
    public String getReviewerName() { return reviewerName; }
    public int getRating() { return rating; }
    public String getComment() { return comment; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
