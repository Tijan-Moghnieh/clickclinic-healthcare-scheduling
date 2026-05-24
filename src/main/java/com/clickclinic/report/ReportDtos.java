package com.clickclinic.report;

public final class ReportDtos {
    private ReportDtos() {
    }

    public record DoctorReportResponse(
            long totalAppointments,
            long scheduledAppointments,
            long checkedInAppointments,
            long completedAppointments,
            long cancelledAppointments,
            long upcomingAppointments,
            long uniquePatients
    ) {
    }
}
