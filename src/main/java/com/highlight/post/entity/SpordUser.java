package com.highlight.post.entity;

import com.highlight.post.enums.AuthProvider;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.User;

import java.util.Collection;
import java.util.Objects;

@Getter
@Setter
@ToString(callSuper = true)
public class SpordUser extends User {

    private String deviceId;
    private String device;
    private AuthProvider authProvider;
    private String phoneNumber;
    private String email;
    private String role;

    private SpordUser(Builder builder) {
        super(builder.username, builder.password, builder.authorities);
        this.deviceId = builder.deviceId;
        this.device = builder.device;
        this.authProvider = builder.authProvider;
        this.phoneNumber = builder.phoneNumber;
        this.email = builder.email;
        this.role = builder.role;
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) return true;
        if (obj == null || getClass() != obj.getClass()) return false;
        if (!super.equals(obj)) return false; // Compare parent class fields

        SpordUser that = (SpordUser) obj;
        return Objects.equals(deviceId, that.deviceId) &&
                Objects.equals(device, that.device) &&
                Objects.equals(authProvider, that.authProvider) &&
                Objects.equals(phoneNumber, that.phoneNumber) &&
                Objects.equals(email, that.email) &&
                Objects.equals(role, that.role);
    }

    @Override
    public int hashCode() {
        return Objects.hash(super.hashCode(), deviceId, device, authProvider, phoneNumber, email, role);
    }

    public static class Builder {
        private String username;
        private String password;
        private Collection<? extends GrantedAuthority> authorities;
        private String deviceId;
        private String device;
        private AuthProvider authProvider;
        private String phoneNumber;
        private String email;
        private String role;

        public Builder username(String username) {
            this.username = username;
            return this;
        }

        public Builder password(String password) {
            this.password = password;
            return this;
        }

        public Builder authorities(Collection<? extends GrantedAuthority> authorities) {
            this.authorities = authorities;
            return this;
        }

        public Builder deviceId(String deviceId) {
            this.deviceId = deviceId;
            return this;
        }

        public Builder device(String device) {
            this.device = device;
            return this;
        }

        public Builder authProvider(AuthProvider authProvider) {
            this.authProvider = authProvider;
            return this;
        }

        public Builder phoneNumber(String phoneNumber) {
            this.phoneNumber = phoneNumber;
            return this;
        }

        public Builder email(String email) {
            this.email = email;
            return this;
        }

        public Builder role(String role) {
            this.role = role;
            return this;
        }

        public SpordUser build() {
            return new SpordUser(this);
        }
    }
}

