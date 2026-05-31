import java.util.List;
import java.util.Scanner;

public class Main {
    // Instantiate the database manager and user input scanner
    private static final FlashcardManager manager = new FlashcardManager();
    private static final Scanner scanner = new Scanner(System.in);

    public static void main(String[] args) {
        System.out.println("=== Flashcard Study Helper Application ===");

        // Keep the application running in a continuous loop until exit
        boolean running = true;
        while (running) {
            System.out.println("\n--- MAIN MENU ---");
            System.out.println("1. View All Flashcards");
            System.out.println("2. Add a New Flashcard");
            System.out.println("3. Delete a Flashcard");
            System.out.println("4. Start Quiz Session Simulation");
            System.out.println("5. Reset Flashcard Statistics");
            System.out.println("6. View Filtered View");
            System.out.println("7. View Sorted View");
            System.out.println("8. Exit Program");
            System.out.print("Select an option (1-8): ");

            String choice = scanner.nextLine();
            // Route the user to the correct method based on their choice
            switch (choice) {
                case "1":
                    printDeck(manager.getFlashcards(null, null), "Current Saved Deck");
                    break;
                case "2":
                    addNewCard();
                    break;
                case "3":
                    deleteCard();
                    break;
                case "4":
                    runQuizSession();
                    break;
                case "5":
                    resetStats();
                    break;
                case "6":
                    printDeck(manager.getFlashcards("Databases", null), "Filtered Views: Category 'Databases' Only");
                    break;
                case "7":
                    printDeck(manager.getFlashcards(null, "performance"), "Sorted Views: By Success Percentage Descending");
                    break;
                case "8":
                    running = false; // Break the while loop to end the program
                    System.out.println("Exiting program. Goodbye!");
                    break;
                default:
                    System.out.println("Invalid option. Please choose between 1 and 8.");
            }
        }
        scanner.close(); // Close scanner resource
    }

    // Gathers user input to pass to the database engine
    private static void addNewCard() {
        System.out.print("Enter Question: ");
        String q = scanner.nextLine();
        System.out.print("Enter Answer: ");
        String a = scanner.nextLine();
        System.out.print("Enter Category (e.g., Databases, Programming): ");
        String c = scanner.nextLine();

        // Check if the card successfully passed validation and saved
        if (manager.addFlashcard(q, a, c)) {
            System.out.println("Success! Flashcard saved to database.");
        }
    }

    // Handles removing a card by its primary ID number
    private static void deleteCard() {
        printDeck(manager.getFlashcards(null, null), "Select an ID to Delete");
        System.out.print("Enter the Question ID to remove: ");
        try {
            int id = Integer.parseInt(scanner.nextLine()); // Convert text input to numerical integer
            if (manager.deleteFlashcard(id)) {
                System.out.println("Flashcard successfully deleted.");
            } else {
                System.out.println("No flashcard found with that ID.");
            }
        } catch (NumberFormatException e) {
            System.out.println("Invalid input. Please enter a valid numerical ID.");
        }
    }

    // Handles resetting counters back to zero
    private static void resetStats() {
        printDeck(manager.getFlashcards(null, null), "Select an ID to Reset");
        System.out.print("Enter the Question ID to reset statistics for: ");
        try {
            int id = Integer.parseInt(scanner.nextLine());
            manager.resetStatistics(id); // Execute database reset routine
            System.out.println("Statistics cleared back to 0% successfully.");
        } catch (NumberFormatException e) {
            System.out.println("Invalid input.");
        }
    }

    // Simulates a flashcard quiz session evaluation
    private static void runQuizSession() {
        System.out.println("\n--- Starting Quiz Evaluation Mode ---");
        List<Flashcard> quizCards = manager.getFlashcards(null, null);

        // Fail-safe check in case the database is completely empty
        if (quizCards.isEmpty()) {
            System.out.println("No questions available to quiz. Try adding some cards first!");
            return;
        }

        Flashcard targetCard = quizCards.get(0); // Fetch the first available card from the list
        System.out.println("Question: " + targetCard.getQuestionText());
        System.out.print("Your Answer: ");
        String userInput = scanner.nextLine();

        // Checks if user input matches correct answer
        if (userInput.equalsIgnoreCase(targetCard.getAnswerText())) {
            System.out.println("Success! Correct Answer.");
            manager.updateStatistics(targetCard.getQuestionId(), true); // Log success in DB
        } else {
            System.out.println("Incorrect. The right answer was: " + targetCard.getAnswerText());
            manager.updateStatistics(targetCard.getQuestionId(), false); // Log attempt only in DB
        }
    }

    // Loop through and print arrays cleanly to the terminal
    private static void printDeck(List<Flashcard> cards, String title) {
        System.out.println("\n>>> " + title + " <<<");
        if (cards.isEmpty()) {
            System.out.println("No matching questions found.");
            return;
        }
        for (Flashcard card : cards) {
            System.out.println(card); // Triggers custom toString() format automatically
        }
    }
}