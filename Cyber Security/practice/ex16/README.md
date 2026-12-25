# ex16: a door finder for manifests (Lesson 16)

You write a tool that a team can run on each pull request. Run the commands in the `practice` folder.

1. **Read first, without the tool.** Open `ex16/manifests/splitsafe-before.xml`. Write down every door, who can use it, and whether that is a problem.
2. **Run:** `./gradlew :ex16:starter:test`
3. **Complete** `ex16/starter/src/main/kotlin/ex16/ManifestAudit.kt`. The comment in the file describes the output.
4. **Compare** with `ex16/solution/`. Then compare the output with your list from step 1.
5. **Use it on a real app** that you build yourself, or that you are allowed to test. Take the merged manifest. After a build it lies below `app/build/intermediates/merged_manifests/`.

**Questions for your notes**

- The tool reports `link: .InviteActivity` even in the repaired version. Which three things would you check in the code of this activity?
- What can this tool never see? Name two problems with exported components that are not visible in the manifest.

**Portfolio:** the tool itself, with tests, and a finding for `ReceiptProvider` in `findings/ex16.md`. Group: [MASVS-PLATFORM](https://mas.owasp.org/MASVS/). Use the format from Lesson 14.
