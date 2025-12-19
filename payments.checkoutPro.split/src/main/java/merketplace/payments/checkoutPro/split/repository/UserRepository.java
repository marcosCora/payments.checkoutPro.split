package merketplace.payments.checkoutPro.split.repository;

import merketplace.payments.checkoutPro.split.entity.User;
import org.springframework.stereotype.Repository;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Repository
public class UserRepository {
    private final List<User> users = new ArrayList<>();

    public UserRepository(){
        ObjectMapper objectMapper = new ObjectMapper();
        InputStream inputStream = getClass().getResourceAsStream("/db/users.json");
        TypeReference<List<User>> typeReference = new TypeReference<>() {};
        List<User> loadedUsers = objectMapper.readValue(inputStream, typeReference);
        users.addAll(loadedUsers);
    }

    public List<User> findAll(){
        return users;
    }

    public Optional<User> findById(Long id){
        return users.stream().filter(u -> u.getId().equals(id)).findFirst();
    }

    public User save(User user) throws IOException {
        if (user.getId() == null) {
            Long newId = users.stream()
                    .map(User::getId)
                    .max(Long::compare)
                    .orElse(0L) + 1;
            user.setId(newId);
            users.add(user);
        } else {
            users.removeIf(u -> u.getId().equals(user.getId()));
            users.add(user);
        }

        // Persistir a JSON
        File file = new File("src/main/resources/db/users.json");
        ObjectMapper objectMapper = new ObjectMapper();
        objectMapper.writerWithDefaultPrettyPrinter().writeValue(file, users);

        return user;
    }

}
