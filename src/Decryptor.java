import java.io.*;
import java.net.Socket;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.security.*;
import java.security.spec.*;
import javax.crypto.*;
import javax.crypto.spec.IvParameterSpec;
import javax.crypto.spec.SecretKeySpec;

public class Decryptor {

    public static void main(String[] args) throws Exception {

        //Ensure host, port and userid are provided
        if (args.length != 3) {
            System.out.println("Usage: java Decryptor host port userid");
            return;
        }

        String host = args[0];
        int port = Integer.parseInt(args[1]);
        String userid = args[2];
        System.out.println(
                "Dear customer, thank you for purchasing this software.\n" +
                        "We are here to help you recover your files from this horrible attack.\n" +
                        "Trying to decrypt files..."
        );

        byte[] encryptedAES = Files.readAllBytes(Paths.get("aes.key"));
        byte[] prvBytes = Files.readAllBytes(Paths.get(userid + ".prv"));
        PKCS8EncodedKeySpec prvSpec = new PKCS8EncodedKeySpec(prvBytes);
        KeyFactory kf = KeyFactory.getInstance("RSA");
        PrivateKey privateKey = kf.generatePrivate(prvSpec);
        Signature sig = Signature.getInstance("SHA256withRSA");

        sig.initSign(privateKey);
        sig.update(userid.getBytes());
        sig.update(encryptedAES);

        byte[] signature = sig.sign();
        Socket socket = new Socket(host, port);
        DataOutputStream dos = new DataOutputStream(socket.getOutputStream());
        DataInputStream dis = new DataInputStream(socket.getInputStream());

        dos.writeUTF(userid);
        dos.writeInt(encryptedAES.length);
        dos.write(encryptedAES);
        dos.writeInt(signature.length);
        dos.write(signature);
        dos.flush();

        //receive verification result from server
        boolean verified = dis.readBoolean();
        if (!verified) {
            System.out.println(
                    "Unfortunately we cannot verify your identity.\n" +
                            "Please try again, making sure that you have the correct\n" +
                            "signature key in place and have entered the correct userid."
            );
            socket.close();
            return;
        }

        int keyLen = dis.readInt();

        byte[] aesKeyBytes = new byte[keyLen];


        dis.readFully(aesKeyBytes);

        socket.close();

        SecretKeySpec aesKey = new SecretKeySpec(aesKeyBytes, "AES");

        byte[] encryptedFile = Files.readAllBytes(Paths.get("test.txt.cry"));

        byte[] iv = new byte[16];

        IvParameterSpec ivSpec = new IvParameterSpec(iv);

        Cipher cipher = Cipher.getInstance("AES/CBC/PKCS5Padding");

        cipher.init(Cipher.DECRYPT_MODE, aesKey, ivSpec);

        byte[] decrypted = cipher.doFinal(encryptedFile);

        Files.write(Paths.get("test.txt"), decrypted);

        System.out.println("Success! Your files have now been recovered!");
    }
}
