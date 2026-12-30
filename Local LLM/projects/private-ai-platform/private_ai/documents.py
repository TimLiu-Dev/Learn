"""The document search of Lessons 23 and 24 as a service for many users."""
from concurrent.futures import ThreadPoolExecutor

from .access import rules
from .parts.hybrid import HybridSearch


class Documents:
    """One thread owns the database and the embedding model, because neither likes several threads. Requests wait in a line."""

    def __init__(self, folder, database, make_embedder):
        self.folder, self.rights = folder, None
        self.thread = ThreadPoolExecutor(1)
        self.hybrid = self.thread.submit(lambda: HybridSearch(database, make_embedder())).result()

    def index(self):
        """Read all documents again. Returns the number of chunks."""
        return self.thread.submit(self._index).result()

    def _index(self):
        self.rights = None  # the new index has the rights of index(), not ours. In the one thread, so no search comes between
        return self.hybrid.index(self.folder)

    def search(self, question, user, k=5):
        """The best k chunks from documents that this user may read at this moment: a list of {"id", "text", "source", "score"}."""
        return self.thread.submit(self._search, question, user, k).result()

    def _search(self, question, user, k):
        """Runs in the one thread. First the rights of this moment, then the search."""
        raise NotImplementedError("_search")  # milestone 2

    def _refresh_rights(self):
        """The search filters inside SQL, with the table `readers`. Write it again if access.json says something new."""
        raise NotImplementedError("_refresh_rights")  # milestone 2
