package com.example;

import java.io.IOException;

final class Fixture {

	void silent() {
		try {
			run();
		} catch (IOException failure) {
		}
	}

	void explained() {
		try {
			run();
		} catch (NumberFormatException ignored) {
			// The save is hand-edited; a bad number must not stop the server.
		}
	}

	void handled() {
		try {
			run();
		} catch (IOException failure) {
			throw new IllegalStateException(failure);
		}
	}

	private void run() throws IOException {
	}
}
