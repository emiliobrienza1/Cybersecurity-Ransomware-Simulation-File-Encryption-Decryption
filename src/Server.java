import java.io.*;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.security.*;
import java.security.spec.*;
import javax.crypto.Cipher;

public class Server {

    public static void main(String[] args) throws Exception {

        //check if user provided port number
        if (args.length != 1) {
            System.out.println("Usage: java Server port");
            return;
        }

        int port = Integer.parseInt(args[0]);
        ServerSocket serverSocket = new ServerSocket(port);
        System.out.println("Server running on port " + port);

        //wait for client to connect
        while (true) {
            Socket client = serverSocket.accept();
            try {
                handleClient(client);
            } catch (Exception e) {
                e.printStackTrace();
            }

            client.close();
        }
    }

    private static void handleClient(Socket socket) throws Exception {

        DataInputStream dis = new DataInputStream(socket.getInputStream());

        DataOutputStream dos = new DataOutputStream(socket.getOutputStream());


        String userid = dis.readUTF();
        System.out.println("User " + userid + " connected.");

        //read the RSA encrypted AES key
        int keyLen = dis.readInt();
        byte[] encryptedAES = new byte[keyLen];
        dis.readFully(encryptedAES);

        //read the digital signature created by the client
        int sigLen = dis.readInt();
        byte[] signature = new byte[sigLen];
        dis.readFully(signature);


        byte[] pubBytes = Files.readAllBytes(Paths.get(userid + ".pub"));

        X509EncodedKeySpec pubSpec = new X509EncodedKeySpec(pubBytes);

        KeyFactory kf = KeyFactory.getInstance("RSA");
        PublicKey userPubKey = kf.generatePublic(pubSpec);


        Signature sig = Signature.getInstance("SHA256withRSA");

        sig.initVerify(userPubKey);
        sig.update(userid.getBytes());
        sig.update(encryptedAES);

        //check that the signature matches the user's public key
        boolean verified = sig.verify(signature);
        if (!verified) {
            System.out.println("Signature not verified.");
            dos.writeBoolean(false);
            dos.flush();
            return;
        }

        System.out.println("Signature verified.");


        byte[] prvFileBytes = Files.readAllBytes(Paths.get("server-b64.prv"));

        String b64 = new String(prvFileBytes, StandardCharsets.UTF_8);
        b64 = b64.replace("\uFEFF", "");
        b64 = b64.replaceAll("\\s+", "");

        byte[] decoded = java.util.Base64.getDecoder().decode(b64);

        PKCS8EncodedKeySpec prvSpec = new PKCS8EncodedKeySpec(decoded);

        PrivateKey masterPrivateKey = kf.generatePrivate(prvSpec);

        Cipher rsa = Cipher.getInstance("RSA/ECB/PKCS1Padding");

        rsa.init(Cipher.DECRYPT_MODE, masterPrivateKey);

        byte[] aesKeyBytes = rsa.doFinal(encryptedAES);

        dos.writeBoolean(true);

        dos.writeInt(aesKeyBytes.length);
        dos.write(aesKeyBytes);
        dos.flush();

        System.out.println("Key decrypted and sent.");
    }
}