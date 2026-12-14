package vn.iotstar.services;

import org.springframework.stereotype.Service;
import vn.iotstar.entity.User;
import vn.iotstar.entity.UserToken;
import vn.iotstar.repository.UserRepository;
import vn.iotstar.repository.UserTokenRepository;
import java.util.List;

@Service
public class UserService {
    private final UserRepository userRepository;
    private final UserTokenRepository userTokenRepository;

    public UserService(UserRepository userRepository, UserTokenRepository userTokenRepository) {
        this.userRepository = userRepository;
        this.userTokenRepository = userTokenRepository;
    }

    public List<User> allUsers() { return userRepository.findAll(); }
    public List<UserToken> tokensForUser(Integer userId) { return userTokenRepository.findByUserIdOrderByCreatedAtDesc(userId); }
}
