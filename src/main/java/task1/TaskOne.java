package task1;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

public class TaskOne {

    //store all the output in this ArrayList for testing purposes
    private static final List<String> bufferOutput = new ArrayList<>();

    public static void main(String[] args) {
        try (Scanner scanner = new Scanner(System.in)) {
            TaskOne taskA = new TaskOne();
            System.out.println("Enter commands: cat, sort, uniq, wc or | ");
            while (true) {
                System.out.print(">> ");
                String input = scanner.nextLine().trim();
                try {
                    taskA.executeCommands(input);
                    //print the output stored in the buffer
                    bufferOutput.forEach(System.out::println);
                } catch (Exception e) {
                    System.out.println("Error: " + e.getMessage());
                } finally {
                    bufferOutput.clear();
                }
            }
        }
    }

    public void executeCommands(String inputString) {
        if (inputString.isBlank()) {
            //ignore empty input
            return;
        }
        //split input on pipe symbol
        String[] pipelineCommands = inputString.split("\\|");
        List<String> currentOutput = null;
        //process each command in pipeline
        for (String cmdStr : pipelineCommands) {
            cmdStr = cmdStr.trim();
            if (cmdStr.isEmpty()) continue;
            //split command into tokens by whitespace
            String[] tokens = cmdStr.split("\\s+");
            String command = tokens[0];
            List<String> commandOutput;
            switch (command) {
                case "cat":
                    if (tokens.length != 2) {
                        throw new IllegalArgumentException("Error: Invalid arguments for cat");
                    }
                    //cat always reads from file
                    commandOutput = readFile(tokens[1]);
                    break;
                case "sort":
                    if (tokens.length == 2) {
                        //sort with file argument
                        commandOutput = readFile(tokens[1]);
                    } else if (currentOutput != null) {
                        //sort piped input
                        commandOutput = new ArrayList<>(currentOutput);
                    } else {
                        throw new IllegalArgumentException("Error: No input provided for sort");
                    }
                    Collections.sort(commandOutput);
                    break;
                case "uniq":
                    if (tokens.length == 2) {
                        //uniq with file argument
                        commandOutput = readFile(tokens[1]);
                    } else if (currentOutput != null) {
                        commandOutput = currentOutput;
                    } else {
                        throw new IllegalArgumentException("Error: No input provided for uniq");
                    }
                    commandOutput = removeConsecutiveDuplicates(commandOutput);
                    break;
                case "wc":
                    boolean linesOnly = false;
                    String fileArg = null;
                    //check for flag (-l) and/or file argument
                    if (tokens.length >= 2 && tokens[1].equals("-l")) {
                        linesOnly = true;
                        if (tokens.length >= 3) {
                            fileArg = tokens[2];
                        }
                    } else if (tokens.length >= 2) {
                        if (!tokens[1].startsWith("-")) {
                            fileArg = tokens[1];
                        }
                    }
                    if (fileArg != null) {
                        //read raw file bytes to calculate correct counts
                        Path path = Paths.get(fileArg);
                        if (!Files.exists(path)) {
                            throw new IllegalArgumentException("Error: Invalid file " + fileArg);
                        }
                        if (Files.isDirectory(path)) {
                            throw new IllegalArgumentException("Error: " + fileArg + " is a directory");
                        }
                        byte[] fileBytes;
                        try {
                            fileBytes = Files.readAllBytes(path);
                        } catch (IOException e) {
                            throw new RuntimeException(e);
                        }
                        long byteCount = fileBytes.length;
                        String fileContent = new String(fileBytes, StandardCharsets.UTF_8);
                        List<String> fileLines = Arrays.asList(fileContent.split("\n", -1));
                        boolean endsWithNewline = fileContent.endsWith("\n");
                        int lineCount = endsWithNewline ? fileLines.size() : fileLines.size() - 1;
                        int wordCount = countWords(fileLines);
                        String wcOutput = linesOnly ? String.valueOf(lineCount)
                                : lineCount + " " + wordCount + " " + byteCount;
                        commandOutput = new ArrayList<>();
                        commandOutput.add(wcOutput);
                    } else if (currentOutput != null) {
                        //wc operating on piped input
                        int lineCount = currentOutput.size();
                        int wordCount = countWords(currentOutput);
                        StringBuilder sb = new StringBuilder();
                        for (int i = 0; i < currentOutput.size(); i++) {
                            sb.append(currentOutput.get(i));
                            if (i != currentOutput.size() - 1) {
                                sb.append("\n");
                            }
                        }
                        int byteCount = sb.toString().getBytes(StandardCharsets.UTF_8).length;
                        String wcOutput = linesOnly ? String.valueOf(lineCount)
                                : lineCount + " " + wordCount + " " + byteCount;
                        commandOutput = new ArrayList<>();
                        commandOutput.add(wcOutput);
                    } else {
                        throw new IllegalArgumentException("Error: No input provided for wc");
                    }
                    break;
                default:
                    //unsupported command
                    throw new IllegalArgumentException("Error: Invalid command " + command);
            }
            //set output of this command as input for next command
            currentOutput = commandOutput;
        }
        bufferOutput.clear();
        if (currentOutput != null) {
            bufferOutput.addAll(currentOutput);
        }
    }

    /**Reads file and returns content as list of strings
    *Throws IllegalArgumentException if file does not exist or is a directory
    */
    private List<String> readFile(String fileName) {
        Path path = Paths.get(fileName);
        if (!Files.exists(path)) {
            throw new IllegalArgumentException("Error: Invalid file " + fileName);
        }
        if (Files.isDirectory(path)) {
            throw new IllegalArgumentException("Error: " + fileName + " is a directory");
        }
        try {
            return Files.readAllLines(path, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    /**Counts total number of words in provided list of lines
    *NOTE : Words are sequences of characters with no whitespace
    */
    private int countWords(List<String> lines) {
        int wordCount = 0;
        for (String line : lines) {
            String trimmed = line.trim();
            if (!trimmed.isEmpty()) {
                wordCount += trimmed.split("\\s+").length;
            }
        }
        return wordCount;
    }

    /**Removes consecutive duplicate lines from the provided list
    *Returns new list with duplicates removed
    */
    private List<String> removeConsecutiveDuplicates(List<String> lines) {
        List<String> result = new ArrayList<>();
        String previous = null;
        for (String line : lines) {
            if (!line.equals(previous)) {
                result.add(line);
                previous = line;
            }
        }
        return result;
    }

    //Return copy of buffer output for testing
    public List<String> getCommandOutput() {
        return new ArrayList<>(bufferOutput);
    }
}