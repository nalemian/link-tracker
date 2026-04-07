package backend.academy.linktracker.bot.service.dialog;

import java.net.URI;
import java.util.List;

/**
 * Состояние диалога при команде /track.
 */
public record TrackDialogState(Long chatId, TrackStep step, URI link, List<String> tags) {}
