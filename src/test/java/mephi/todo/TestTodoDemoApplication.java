package mephi.todo;

import org.springframework.boot.SpringApplication;

public class TestTodoDemoApplication {

	public static void main(String[] args) {
		SpringApplication.from(TodoDemoApplication::main).with(TestcontainersConfiguration.class).run(args);
	}

}
