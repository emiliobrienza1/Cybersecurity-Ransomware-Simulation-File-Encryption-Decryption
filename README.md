# Cybersecurity Ransomware Simulation: File Encryption & Decryption

An educational Java cybersecurity project that simulates a ransomware-style file encryption and recovery workflow in a controlled environment.
The project demonstrates how a file can be encrypted using AES, how the AES key can be protected using RSA public-key encryption, and how a separate client/server recovery process can verify a user with a digital signature before returning the decrypted key.


## Features

- Simulates ransomware-style file encryption
- Encrypts a local test file using AES
- Protects the AES encryption key using RSA
- Deletes the original test file after encryption
- Stores the encrypted output as a `.cry` file
- Uses a client/server recovery process
- Verifies the user using a digital signature
- Decrypts and restores the original file after successful verification
- Demonstrates practical use of symmetric and asymmetric encryption
