public class Flashcard {
    private int questionId;
    private String questionText;
    private String answerText;
    private String categoryName;
    private int timesTested;
    private int timesCorrect;
    private double correctPercentage;

    public Flashcard(int questionId, String questionText, String answerText, String categoryName,
                     int timesTested, int timesCorrect, double correctPercentage) {
        this.questionId = questionId;
        this.questionText = questionText;
        this.answerText = answerText;
        this.categoryName = categoryName;
        this.timesTested = timesTested;
        this.timesCorrect = timesCorrect;
        this.correctPercentage = correctPercentage;
    }

    // Getters
    public int getQuestionId() { return questionId; }
    public String getQuestionText() { return questionText; }
    public String getAnswerText() { return answerText; }
    public String getCategoryName() { return categoryName; }
    public int getTimesTested() { return timesTested; }
    public double getCorrectPercentage() { return correctPercentage; }

    @Override
    public String toString() {
        return String.format("[%s] ID: %d | Q: %s | A: %s | Tested: %d times | Success: %.1f%%",
                categoryName, questionId, questionText, answerText, timesTested, correctPercentage);
    }
}