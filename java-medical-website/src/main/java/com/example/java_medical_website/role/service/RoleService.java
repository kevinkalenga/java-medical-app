package com.example.java_medical_website.role.service;

import com.example.java_medical_website.res.Response;
import com.example.java_medical_website.role.entity.Role;
import java.util.List;

public interface RoleService {
    Response<Role> createRole(Role roleRequest);

    Response<Role> updateRole(Role roleRequest);

    Response<List<Role>> getAllRoles();;

    Response<?> deleteRole(Long id);
}
