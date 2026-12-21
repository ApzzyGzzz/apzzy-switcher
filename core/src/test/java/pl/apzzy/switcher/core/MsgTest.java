package pl.apzzy.switcher.core;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class MsgTest {
	@Test
	void roundTripsKeyAndArguments() {
		String s = Msg.of("apzzy.err.http", "Xbox Live", 503);
		assertTrue(Msg.isKey(s), "spacja w argumencie nie moze psuc rozpoznania klucza");
		assertArrayEquals(new String[]{"apzzy.err.http", "Xbox Live", "503"}, Msg.split(s));
	}

	@Test
	void keyWithoutArguments() {
		assertTrue(Msg.isKey(Msg.of("apzzy.err.declined")));
		assertArrayEquals(new String[]{"apzzy.err.declined"}, Msg.split("apzzy.err.declined"));
	}

	@Test
	void ordinaryExceptionTextIsNotAKey() {
		assertFalse(Msg.isKey(null));
		assertFalse(Msg.isKey("Connection reset"));
		assertFalse(Msg.isKey("apzzy.pl did not respond"));
	}
}
