package com.epam.homework.sports.sport;

public class SportAlreadyExistsException extends RuntimeException {

    public SportAlreadyExistsException(String name) {
        super("Sport '" + name + "' already exists");
    }
}
