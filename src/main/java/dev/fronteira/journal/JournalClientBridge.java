package dev.fronteira.journal;

/**
 * Ponte para o código comum pedir "abra o diário" sem referenciar classes de cliente
 * (que não existem no servidor dedicado). O cliente injeta a ação real em FronteiraClient.
 */
public final class JournalClientBridge {
	private static Runnable openJournal = () -> {
	};

	private JournalClientBridge() {
	}

	public static void setOpenJournal(Runnable action) {
		openJournal = action;
	}

	public static void openJournal() {
		openJournal.run();
	}
}
