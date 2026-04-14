package com.smartserve.restaurant.security;

import com.smartserve.restaurant.entity.User;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

@Component
public class SecurityUtil {

    public static User getCurrentUser() {
        return (User) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
    }

    public static Long getCurrentRestaurantId() {
        return getCurrentUser().getRestaurant().getId();
    }
}
