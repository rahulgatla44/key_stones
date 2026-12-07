
package com.key_stones.Controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import com.key_stones.DTO.CustomerDTO;
import com.key_stones.Service.CustomerService;

@RestController
@RequestMapping("/api/customers")
public class CustomerController {

    private final CustomerService customerService;

    public CustomerController(CustomerService customerService) {
        this.customerService = customerService;
    }

    // ADMIN, MANAGER
    @PostMapping("/create")
    @PreAuthorize("hasAuthority('CREATE_CUSTOMER')")
    public ResponseEntity<CustomerDTO> createCustomer(
            @RequestBody CustomerDTO cus) {

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(customerService.createCustomer(cus));
    }

    // ADMIN, MANAGER
    @PutMapping("/update/{id}")
    @PreAuthorize("hasAnyAuthority('UPDATE_CUSTOMER')")
    public ResponseEntity<CustomerDTO> updateCustomer(
            @PathVariable Long id,
            @RequestBody CustomerDTO cust) {

        return ResponseEntity.ok(
                customerService.updateCustomer(id, cust));
    }

    // ADMIN, MANAGER, DISPATCHER
    @GetMapping("/getCus/{id}")
    @PreAuthorize("hasAuthority('VIEW_CUSTOMER')")
    public ResponseEntity<CustomerDTO> getCustomer(
            @PathVariable Long id) {

        return ResponseEntity.ok(customerService.getCustomer(id));
    }

    // ADMIN, MANAGER, DISPATCHER
    @GetMapping("/getAll")
    @PreAuthorize("hasAuthority('VIEW_CUSTOMER')")
    public ResponseEntity<List<CustomerDTO>> getAllCustomer() {

        return ResponseEntity.ok(customerService.getAlCustomer());
    }

    // ADMIN only
    @DeleteMapping("/delete/{id}")
    @PreAuthorize("hasAuthority('DELETE_CUSTOMER')")
    public ResponseEntity<String> deleteCustomer(
            @PathVariable Long id) {

        customerService.deleteCustomer(id);

        return ResponseEntity.ok("Customer deleted successfully");
    }

    // CUSTOMER: own profile only
    @GetMapping("/my-profile")
    @PreAuthorize("hasAuthority('VIEW_OWN_REQUEST')")
    public ResponseEntity<CustomerDTO> getMyProfile(
            Authentication authentication) {

        return ResponseEntity.ok(
                customerService.getCustomerByEmail(authentication.getName()));
    }
}
