package com.dangerarmy.authservice.repo;

import com.dangerarmy.authservice.model.UserModel;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.CachePut;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.Caching;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;


@Repository
public interface UserRepo extends JpaRepository<UserModel,Integer>{

    @Cacheable(value = "user" ,unless = "#result == null", key = "#email")
    Optional<UserModel> findByEmail(String email);

    @Cacheable(value = "user", unless = "#result == null", key = "#id")
    Optional<UserModel> findById(Integer id);

    @Caching(
            put = {
                    @CachePut(value = "user", key = "#entity.email"),
                    @CachePut(value = "user", key = "#entity.id")
            } ,
            evict = @CacheEvict(value = "allUsers", allEntries = true)
    )
    @Override
    <S extends UserModel> S save(S entity);
}
