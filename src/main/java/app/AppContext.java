package app;

import dao.EnrollmentDAO;
import dao.GradeDAO;
import dao.StudentDAO;
import dao.TranscriptDAO;
import service.GradeService;
import service.RegistrationService;
import service.StudentQueryService;
import service.TranscriptQueryService;

/**
 * Application-scoped singleton that constructs and holds all service objects.
 *
 * <p>Controllers retrieve services via {@code AppContext.getInstance().getXxx()}
 * rather than constructing them directly, ensuring every part of the application
 * shares the same service (and therefore the same underlying JDBC connection).
 *
 * <p>Initialised once on first call, before the JavaFX stage is shown.
 */
public final class AppContext {

    // ── Singleton ─────────────────────────────────────────────────────────────

    private static volatile AppContext instance;

    private AppContext() {
        studentQueryService      = new StudentQueryService(new StudentDAO());
        registrationService      = new RegistrationService(new EnrollmentDAO());
        gradeService             = new GradeService(new GradeDAO());
        transcriptQueryService   = new TranscriptQueryService(new TranscriptDAO());
    }

    /** Thread-safe double-checked locking initialisation. */
    public static AppContext getInstance() {
        if (instance == null) {
            synchronized (AppContext.class) {
                if (instance == null) {
                    instance = new AppContext();
                }
            }
        }
        return instance;
    }

    // ── Service references ────────────────────────────────────────────────────

    private final StudentQueryService    studentQueryService;
    private final RegistrationService    registrationService;
    private final GradeService           gradeService;
    private final TranscriptQueryService transcriptQueryService;

    // ── Accessors ─────────────────────────────────────────────────────────────

    public StudentQueryService    getStudentQueryService()    { return studentQueryService;    }
    public RegistrationService    getRegistrationService()    { return registrationService;    }
    public GradeService           getGradeService()           { return gradeService;           }
    public TranscriptQueryService getTranscriptQueryService() { return transcriptQueryService; }
}
