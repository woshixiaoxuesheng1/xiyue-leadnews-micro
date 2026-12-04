#!/bin/bash
# 为「我的」链路造测试数据：收藏、阅读、评论
set -e
AR=http://127.0.0.1:51802
BH=http://127.0.0.1:51805
CM=http://127.0.0.1:51806
US=http://127.0.0.1:51801
H_JSON="Content-Type: application/json"

IDS=$(mysql -h 127.0.0.1 -uroot -p123456 -N -B --default-character-set=utf8mb4 \
  -e "select id from leadnews_article.ap_article order by publish_time desc limit 8;" 2>/dev/null)

echo "候选文章:"
echo "$IDS"

i=0
for id in $IDS; do
  i=$((i+1))
  if [ $i -le 3 ]; then
    r=$(curl -s -X POST "$AR/api/v1/collection_behavior" -H "$H_JSON" -H "userId: 4" \
      -d "{\"entryId\":$id,\"type\":0,\"operation\":0}")
    echo "收藏 $id -> $r"
  fi
  if [ $i -le 4 ]; then
    r=$(curl -s -X POST "$BH/api/v1/read_behavior" -H "$H_JSON" -H "userId: 4" \
      -d "{\"articleId\":$id,\"count\":1,\"readDuration\":30,\"percentage\":80,\"loadDuration\":1}")
    echo "阅读 $id -> $r"
  fi
done

# 两条评论
first=$(echo "$IDS" | head -1)
second=$(echo "$IDS" | sed -n '2p')
curl -s -X POST "$CM/api/v1/comment/save" -H "$H_JSON" -H "userId: 4" \
  -d "{\"articleId\":$first,\"content\":\"这篇排查思路很清晰，收藏了慢慢看。\"}" | head -c 200
echo
curl -s -X POST "$CM/api/v1/comment/save" -H "$H_JSON" -H "userId: 4" \
  -d "{\"articleId\":$second,\"content\":\"补充一点：索引失效还有隐式类型转换这种情况。\"}" | head -c 200
echo
# 点赞（第 5-7 篇，避开已收藏的前三篇）
i=0
for id in $IDS; do
  i=$((i+1))
  if [ $i -ge 5 ] && [ $i -le 7 ]; then
    r=$(curl -s -X POST "$BH/api/v1/likes_behavior" -H "$H_JSON" -H "userId: 4" \
      -d "{\"articleId\":$id,\"type\":0,\"operation\":0}")
    echo "点赞 $id -> $r"
  fi
done

# 关注两个作者
for author in 101 106; do
  r=$(curl -s -X POST "$US/api/v1/user/user_follow" -H "$H_JSON" -H "userId: 4" \
    -d "{\"authorId\":$author,\"operation\":0}")
  echo "关注作者 $author -> $r"
done

echo "=== 统计 ==="
curl -s "$US/api/v1/user/statistics" -H "userId: 4"
echo
