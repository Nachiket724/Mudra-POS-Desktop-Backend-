package com.smartserve.restaurant.customer.service;

import com.smartserve.restaurant.customer.dto.CreateCustomerDTO;
import com.smartserve.restaurant.customer.dto.CustomerDTO;
import com.smartserve.restaurant.customer.dto.UpdateCustomerDTO;
import com.smartserve.restaurant.customer.entity.Customer;
import com.smartserve.restaurant.customer.repository.CustomerRepository;
import com.smartserve.restaurant.exception.ResourceNotFoundException;
import com.smartserve.restaurant.repository.RestaurantRepository;
import com.smartserve.restaurant.security.SecurityUtil;
import com.smartserve.restaurant.staff.capability.CapabilityChecker;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class CustomerService {

    private final CustomerRepository customerRepository;
    private final RestaurantRepository restaurantRepository;
    private final CapabilityChecker capabilityChecker;

    @Transactional
    public CustomerDTO createCustomer(CreateCustomerDTO dto) {
        capabilityChecker.requireCapability("CUSTOMER_CREATE");

        Long restaurantId = SecurityUtil.getCurrentRestaurantId();
        var restaurant = restaurantRepository.findById(restaurantId)
                .orElseThrow(() -> new ResourceNotFoundException("Restaurant not found"));

        Customer customer = Customer.builder()
                .restaurant(restaurant)
                .name(dto.getName())
                .phone(dto.getPhone())
                .email(dto.getEmail())
                .address(dto.getAddress())
                .build();

        return toDTO(customerRepository.save(customer));
    }

    @Transactional
    public CustomerDTO updateCustomer(Long customerId, UpdateCustomerDTO dto) {
        capabilityChecker.requireCapability("CUSTOMER_UPDATE");

        Long restaurantId = SecurityUtil.getCurrentRestaurantId();
        Customer customer = customerRepository.findByIdAndRestaurantId(customerId, restaurantId)
                .orElseThrow(() -> new ResourceNotFoundException("Customer not found"));

        if (dto.getName() != null) {
            customer.setName(dto.getName());
        }
        if (dto.getPhone() != null) {
            customer.setPhone(dto.getPhone());
        }
        if (dto.getEmail() != null) {
            customer.setEmail(dto.getEmail());
        }
        if (dto.getAddress() != null) {
            customer.setAddress(dto.getAddress());
        }

        return toDTO(customerRepository.save(customer));
    }

    public List<CustomerDTO> getCustomers() {
        capabilityChecker.requireCapability("CUSTOMER_VIEW");

        Long restaurantId = SecurityUtil.getCurrentRestaurantId();
        return customerRepository.findByRestaurantId(restaurantId).stream()
                .map(this::toDTO)
                .toList();
    }

    private CustomerDTO toDTO(Customer customer) {
        return CustomerDTO.builder()
                .id(customer.getId())
                .name(customer.getName())
                .phone(customer.getPhone())
                .email(customer.getEmail())
                .address(customer.getAddress())
                .build();
    }
}
