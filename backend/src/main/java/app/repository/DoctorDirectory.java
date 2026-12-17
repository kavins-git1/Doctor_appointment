package app.repository;

public final class DoctorDirectory {

  private DoctorDirectory() {}

  public static final String LIVE =
    " from doctors d join users u on d.id=u.id where u.active and d.approval='APPROVED' ";
}
