package com.learn.springbatch.processor;

import com.learn.springbatch.entity.Person;
import org.jspecify.annotations.Nullable;
import org.springframework.batch.infrastructure.item.ItemProcessor;

public class PersonProcessor implements ItemProcessor<Person, Person> {

    @Override
    public @Nullable Person process(Person person) {
        person.setFirstName(person.getFirstName().trim().toUpperCase());
        person.setLastName(person.getLastName().trim().toUpperCase());
        return person;
    }

}
