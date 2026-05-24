package com.clickclinic.user;

public final class UserDtos {
    private UserDtos() {
    }

    public record UserSummary(Long id, String name, String email, Role role, String specialty, String department) {
        static UserSummary from(User user) {
            return new UserSummary(user.getId(), user.getName(), user.getEmail(), user.getRole(), user.getSpecialty(), user.getDepartment());
        }
    }
}
