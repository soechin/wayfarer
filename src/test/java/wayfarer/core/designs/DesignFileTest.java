package wayfarer.core.designs;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class DesignFileTest {
	private static final String USER = "tell the user, who can change the file: ";

	@Test
	void aFileWithoutHeadingsIsOnePart() throws Exception {
		DesignFile file = DesignFile.read("stone at=0..2,0,0\n\nglass at=1,1,0\n");
		assertEquals(1, file.parts().size());
		DesignPart part = file.parts().getFirst();
		assertEquals("part 1 in lines 1 to 3", part.where());
		assertEquals(List.of("stone at=0..2,0,0", "glass at=1,1,0"), part.design().lines());
	}

	@Test
	void headingsDivideAFileIntoParts() throws Exception {
		DesignFile file = DesignFile.read("# build 1\nstone at=0,0,0\n\n#build 2\ndirt at=0,1,0\r\nglass at=0,2,0\n  #  build  3  \nsand at=0,3,0");
		assertEquals(List.of("part 1 in lines 1 to 3", "part 2 in lines 4 to 6", "part 3 in lines 7 to 8"), file.parts().stream().map(DesignPart::where).toList());
		assertEquals(List.of(1, 2, 3), file.parts().stream().map(DesignPart::number).toList());
		assertEquals(List.of("dirt at=0,1,0", "glass at=0,2,0"), file.parts().get(1).design().lines());
		assertEquals(3, file.designs().size());
	}

	@Test
	void theLinesInFrontSayWhatItIs() throws Exception {
		DesignFile file = DesignFile.read("# A tea house.\n\n## Its door is in the south.\n#\n# build 1\nstone at=0,0,0");
		assertEquals("A tea house. / Its door is in the south.", file.about());
		assertNull(file.parts().getFirst().about());
	}

	@Test
	void theLinesOfAPartSayWhatThatIs() throws Exception {
		DesignFile file = DesignFile.read("# build 1: the floor\nstone at=0,0,0\n# build 2\n# -3 is the lowest layer\ndirt at=0,1,0\n# with grass\ndirt at=0,2,0");
		assertNull(file.about());
		assertEquals("the floor", file.parts().getFirst().about());
		assertEquals("-3 is the lowest layer / with grass", file.parts().getLast().about());
		assertEquals(List.of("dirt at=0,1,0", "dirt at=0,2,0"), file.parts().getLast().design().lines());
	}

	@Test
	void withoutHeadingsAllSuchLinesAreAboutTheFile() throws Exception {
		DesignFile file = DesignFile.read("# A wall.\nstone at=0,0,0\n# Built last year.");
		assertEquals("A wall. / Built last year.", file.about());
		assertNull(file.parts().getFirst().about());
	}

	@Test
	void whatOnlyLooksLikeAHeadingIsNone() throws Exception {
		for (String line : List.of("# build", "# build one", "# builds 2", "# build 1st floor", "# rebuild 1", "# build 123456789")) {
			assertEquals(1, DesignFile.read(line + "\nstone at=0,0,0").parts().size(), line);
			assertEquals(line.substring(2), DesignFile.read(line + "\nstone at=0,0,0").about());
		}
	}

	@Test
	void headingsAreNumberedOneAfterTheOther() {
		String hint = USER + "number the headings one after the other, beginning with # build 1";
		assertUnreadable("line 1: this is the heading of build 2, and build 1 comes next", hint, "# build 2\nstone at=0,0,0");
		assertUnreadable("line 3: this is the heading of build 3, and build 2 comes next", hint, "# build 1\nstone at=0,0,0\n# build 3\nstone at=0,1,0");
		assertUnreadable("line 3: this is the heading of build 1, and build 2 comes next", hint, "# build 1\nstone at=0,0,0\n# build 1\nstone at=0,1,0");
	}

	@Test
	void blocksInFrontOfTheFirstHeadingAreRefused() {
		assertUnreadable("line 3: this stands before the heading # build 1", USER + "write all blocks below a heading", "# A house\n\nstone at=0,0,0\n# build 1\ndirt at=0,1,0");
	}

	@Test
	void whatCannotBeReadIsToldWithItsLineInTheFile() throws Exception {
		DesignFile file = DesignFile.read("# A house\n# build 1\nstone at=0,0,0\n# build 2\n# the walls\nstone at=0,1,0\nglass at=0;1;0");
		assertEquals(List.of("stone at=0,0,0"), file.parts().getFirst().design().lines());
		Unreadable why = assertThrows(Unreadable.class, () -> file.parts().getLast().design());
		assertEquals("line 7: 0 is no position", why.getMessage());
		assertThrows(Unreadable.class, file::designs);
	}

	@Test
	void whatIsAboutSeveralLinesIsToldWithThoseOfThePart() throws Exception {
		DesignFile file = DesignFile.read("# build 1\nstone at=0,0,0\n# build 2\n\n# build 3\noak_door at=0,0,0\nglass at=0,1,0\n");
		Unreadable empty = assertThrows(Unreadable.class, () -> file.parts().get(1).design());
		assertEquals("part 2 in lines 3 to 4: no block is named", empty.getMessage());
		Unreadable crossed = assertThrows(Unreadable.class, () -> file.parts().get(2).design());
		assertEquals("part 3 in lines 5 to 7: oak_door at=0,0,0 also takes 0,1,0, and glass at=0,1,0 takes that place, too", crossed.getMessage());
	}

	@Test
	void withoutAHintTheUserIsOnlyTold() {
		assertEquals("ERR NOT_READ | the design \"house.txt\" cannot be read: it is damaged | hint=tell the user, who can change the file",
			new Unreadable("it is damaged", null).error("house.txt", false).text());
	}

	private static void assertUnreadable(String reason, String hint, String text) {
		assertEquals("ERR NOT_READ | the design \"house.txt\" cannot be read: " + reason + " | hint=" + hint,
			assertThrows(Unreadable.class, () -> DesignFile.read(text)).error("house.txt", false).text());
	}
}
