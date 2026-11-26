package sst.stefano.main;

import javafx.application.Application;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.input.KeyEvent;
import javafx.stage.Stage;
import lombok.extern.slf4j.Slf4j;
import sst.stefano.data.Word;
import sst.stefano.data.WordList;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.util.Objects;

@Slf4j
public class Stefano extends Application {

    public static final int MAX_LAST_WORD_LIST = 10;
    private static final int RIGHT = 1;
    @FXML
    private Label resultLabel;
    @FXML
    private Label fromTextLabel;
    @FXML
    private TextField toTextField;
    @FXML
    private Label fromSolutionLabel;
    @FXML
    private Label yourAnswerLabel;
    @FXML
    private Label toSolutionLabel;
    @FXML
    private Label exercicesLabel;
    @FXML
    private Label successLabel;
    @FXML
    private Label failedLabel;
    @FXML
    private Label averageLabel;
    @FXML
    private Label wordStatLabel;
    @FXML
    private Label prevWordStatLabel;
    @FXML
    private Label currentStraightLabel;
    @FXML
    private Label bestStraightLabel;
    @FXML
    private Button checkButton;
    @FXML
    private Label wordsInDicoLabel;
    @FXML
    private ProgressIndicator progressBar;
    @FXML
    private Label unknownWordsInDico;
    @FXML
    private TableView<Word> recentWordsTable;
    @FXML
    private TableColumn<Word, Number> statColumn;

    private final DicoFileManager dicoFileManager = new DicoFileManager();
    private WordList wordList = new WordList();
    private Word currentWord = null;
    private boolean proposeSameWord = false;

    private ObservableList<Word> lastFiveWordsList = null;

    /**
     * The main entry point for the application.
     *
     * @param args The command-line arguments.
     */
    public static void main(String[] args) {
        launch(args);
    }

    @Override
    public void start(Stage primaryStage) {
        int windowWidth = 800;
        int windowHeight = 1024;

        configureLogger();
        wordList = dicoFileManager.loadFile();

        FXMLLoader loader = new FXMLLoader(Stefano.class.getResource("stefano.fxml"));
        loader.setController(this);
        Parent root;
        try {
            root = loader.load();
        } catch (IOException e) {
            throw new IllegalStateException("Cannot load the Stefano view", e);
        }

        // set icon
        primaryStage.getIcons().add(getImage(StefanoConstants.IMG_ITALY_FLAG_ICON_24_PNG));

        // set title
        String version = "Stefano v " + StefanoConstants.getAPIVersion();
        primaryStage.setTitle(version);
        log.info(version);

        Scene scene = new Scene(root, windowWidth, windowHeight);
        primaryStage.setScene(scene);

        scene.getStylesheets().add(Objects.requireNonNull(Stefano.class.getResource("stefano.css")).toExternalForm());

        primaryStage.show();

        updateStat();
        proposeAWord();
    }

    private void configureLogger() {
        // Handler handler = new FileHandler("logs/Stefano.log.%g", 1024 * 1024
        // * 1024, 10, true);
        // handler.setFormatter(new SimpleFormatter());
        // logger.addHandler(handler);
    }

    @FXML
    private void initialize() {
        fromTextLabel.setId("from-label");
        toTextField.setId("input-textfield");
        toSolutionLabel.setId("result-textfield");
        lastFiveWordsList = FXCollections.observableArrayList();
        recentWordsTable.setItems(lastFiveWordsList);
        statColumn.setCellFactory(column -> new TableCell<>() {
            private final ProgressBar statProgressBar = new ProgressBar();

            {
                statProgressBar.setMaxWidth(Double.MAX_VALUE);
            }

            @Override
            protected void updateItem(Number stat, boolean empty) {
                super.updateItem(stat, empty);
                setText(null);
                if (empty || stat == null) {
                    setGraphic(null);
                } else {
                    statProgressBar.setProgress(stat.doubleValue());
                    setGraphic(statProgressBar);
                }
            }
        });

        checkButton.setOnAction(e -> check());

        toTextField.addEventFilter(KeyEvent.KEY_TYPED, t -> {
            if ("\r".equals(t.getCharacter())) {
                check();
            }
        });

        toTextField.requestFocus();
    }

    private void updateStat() {
        wordList.updateStat();

        exercicesLabel.setText(StefanoConstants.decimalNumberFormat.format(wordList.getUsed()));
        successLabel.setText(StefanoConstants.decimalNumberFormat.format(wordList.getSuccess()));
        failedLabel.setText(StefanoConstants.decimalNumberFormat.format(wordList.getFailed()));
        averageLabel.setText(calculateAverage());
        currentStraightLabel.setText("" + wordList.getCurrentStraight());
        bestStraightLabel.setText("" + wordList.getBestStraight());
    }

    private double getProgress() {
        return ((double) wordList.getUnknownWordsListSize()) / ((double) wordList.getWordsListSize());
    }

    private String calculateAverage() {
        return StefanoConstants.decimalPercentFormat.format(((double) wordList.getSuccess() / (double) wordList.getUsed()));
    }

    private void proposeAWord() {
        Word newWord;
        if (null == currentWord || !proposeSameWord) {
            do {
                newWord = wordList.random();
            } while (1 < wordList.getUnknownWordsListSize() && newWord.equals(currentWord));
            currentWord = newWord;
        }

        if (currentWord.isSpecialWord()) {
            fromTextLabel.setId("from-special-label");
        } else {
            fromTextLabel.setId("from-label");
        }
        fromTextLabel.setText(currentWord.getFrancais());
        initToTextField(currentWord.getItalien());
        wordStatLabel.setText(currentWord.getWordStat());
        updateProgressBar();
        proposeSameWord = false;

        int index = lastFiveWordsList.indexOf(currentWord);
        if (-1 != index) {
            lastFiveWordsList.remove(index);
        }
    }

    private void initToTextField(String italian) {
        int indexOf = italian.indexOf(" ");
        if (-1 == indexOf) {
            indexOf = italian.indexOf("'");
        }
        toTextField.setText("");

        if (-1 != indexOf) {
            String article = italian.substring(0, indexOf + 1);
            toTextField.setText(article);
            toTextField.positionCaret(article.length());
        }
    }

    private void updateProgressBar() {
        wordsInDicoLabel.setText(StefanoConstants.decimalNumberFormat.format(wordList.getWordsListSize()));
        progressBar.setProgress(getProgress());
        String unknownCount = String.format("%d / %d", wordList.getUnknownWordsInDico(), wordList.getUnknownWordsListSize());
        unknownWordsInDico.setText(unknownCount);
        ;
    }

    protected void check() {
        String proposal = toTextField.getText();
        if (currentWord.getItalien().equalsIgnoreCase(proposal)) {
            resultLabel.setText("OK !");
            resultLabel.setId("result-textfield-ok");
            wordList.success(!proposal.equalsIgnoreCase(toSolutionLabel.getText()) || 1 == wordList.getUnknownWordsListSize());
            currentWord.checkResult();

            log.info(" OK       : {}", currentWord.toString(false));
            updateLastWords();
        } else {
            proposeSameWord = true;
            resultLabel.setText("ERREUR !");
            resultLabel.setId("result-textfield-failed");
            wordList.failed();

            log.info(" ERREUR   : {}", currentWord);
            log.info(" Solution : {}", currentWord.getItalien());
            log.info(" Answer   : {}", proposal);
        }

        prevWordStatLabel.setText(currentWord.getWordStat());

        updateStat();

        fromSolutionLabel.setText(currentWord.getFrancais());
        toSolutionLabel.setText(currentWord.getItalien());
        yourAnswerLabel.setText(proposal);

        dicoFileManager.saveFile(wordList);

        proposeAWord();
    }

    private void updateLastWords() {
        int index = lastFiveWordsList.indexOf(currentWord);
        try {
            lastFiveWordsList.remove((-1 == index) ? MAX_LAST_WORD_LIST : index);
        } catch (IndexOutOfBoundsException e) {
            // nothig to do
        }
        lastFiveWordsList.add(0, currentWord);
    }

    private Image getImage(String filename) {
        File file = null;
        Image image = null;
        try {
            file = new File(filename);
            FileInputStream fileInputStream = new FileInputStream(file);
            image = new Image(fileInputStream, 30, 30, true, true);
        } catch (FileNotFoundException e) {
            log.error("Cannot load image file <" + filename + ">, file=" + file, e);
            System.exit(-RIGHT);
        }
        return image;
    }
}
