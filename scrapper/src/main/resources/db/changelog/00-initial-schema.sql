CREATE TABLE chats
(
    id BIGINT PRIMARY KEY
);

CREATE TABLE links
(
    id           BIGSERIAL PRIMARY KEY,
    url          TEXT NOT NULL UNIQUE,
    last_updated TIMESTAMP
);

CREATE TABLE link_chat
(
    chat_id BIGINT NOT NULL REFERENCES chats (id) ON DELETE CASCADE,
    link_id BIGINT NOT NULL REFERENCES links (id) ON DELETE CASCADE,
    PRIMARY KEY (chat_id, link_id)
);

CREATE TABLE tags
(
    id   BIGSERIAL PRIMARY KEY,
    name TEXT NOT NULL UNIQUE
);

CREATE TABLE link_tag
(
    chat_id BIGINT NOT NULL,
    link_id BIGINT NOT NULL,
    tag_id BIGINT NOT NULL REFERENCES tags (id) ON DELETE CASCADE,
    PRIMARY KEY (chat_id, link_id, tag_id),
    FOREIGN KEY (chat_id, link_id) REFERENCES link_chat (chat_id, link_id) ON DELETE CASCADE
);

CREATE INDEX index_link_chat_chat_id ON link_chat (chat_id);
CREATE INDEX index_link_chat_link_id ON link_chat (link_id);
CREATE INDEX index_link_tag_chat_link ON link_tag (chat_id, link_id);
CREATE INDEX index_link_tag_tag_id ON link_tag (tag_id);
