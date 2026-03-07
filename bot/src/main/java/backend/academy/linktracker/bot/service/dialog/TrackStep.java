package backend.academy.linktracker.bot.service.dialog;

/**
 * Шаг в диалоге при команде /track.
 */
public enum TrackStep {
    WAITING_FOR_LINK,
    WAITING_FOR_TAGS
}
